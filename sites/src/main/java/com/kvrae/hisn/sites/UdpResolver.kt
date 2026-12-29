package com.kvrae.hisn.sites

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Asks the network's own DNS [servers], for Android 9 and older. */
class UdpResolver(private val port: Int = 53, private val servers: () -> List<InetAddress>) : Resolver {
    private val threads = ThreadPoolExecutor(THREADS, THREADS, 30, TimeUnit.SECONDS, LinkedBlockingQueue())
        .apply { allowCoreThreadTimeOut(true) }

    override fun resolve(query: ByteArray, done: (ByteArray?) -> Unit) = try {
        threads.execute { done(servers().take(MAX_SERVERS).firstNotNullOfOrNull { ask(it, query) }) }
    } catch (_: RejectedExecutionException) {
        done(null)
    }

    fun close() = threads.shutdown()

    private fun ask(server: InetAddress, query: ByteArray): ByteArray? = try {
        DatagramSocket().use { socket ->
            socket.soTimeout = TIMEOUT_MS
            // Only this server can answer then.
            socket.connect(server, port)
            socket.send(DatagramPacket(query, query.size))
            val packet = DatagramPacket(ByteArray(MAX_SIZE), MAX_SIZE)
            do {
                packet.length = MAX_SIZE
                socket.receive(packet)
            } while (packet.length < 12 || packet.data.u16(0) != query.u16(0))
            val answer = packet.data.copyOf(packet.length)
            if (answer[2].toInt() and TRUNCATED == 0) answer else askForAll(server, query) ?: answer
        }
    } catch (_: IOException) {
        null
    }

    /** Long answers don't fit into one packet, and are asked for again over TCP. */
    private fun askForAll(server: InetAddress, query: ByteArray): ByteArray? = try {
        Socket().use { socket ->
            socket.soTimeout = TIMEOUT_MS
            socket.connect(InetSocketAddress(server, port), TIMEOUT_MS)
            DataOutputStream(socket.getOutputStream()).run {
                write(byteArrayOf((query.size shr 8).toByte(), query.size.toByte()) + query)
                flush()
            }
            DataInputStream(socket.getInputStream()).run { ByteArray(readUnsignedShort()).also(::readFully) }
                .takeIf { it.size >= 12 }
        }
    } catch (_: IOException) {
        null
    }

    private companion object {
        const val THREADS = 24
        const val MAX_SERVERS = 3
        const val TIMEOUT_MS = 2_000
        const val MAX_SIZE = 4_096
        const val TRUNCATED = 0x02
    }
}
