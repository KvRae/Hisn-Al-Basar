package com.kvrae.faraj.sites

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import java.io.FileDescriptor
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

/**
 * Reads DNS queries from the VPN interface on its own thread and writes back the answers.
 * [onUnreachable] reports whether the filter can be reached; [onFailure] means the tunnel broke.
 */
class DnsTunnel(
    context: Context,
    private val vpn: ParcelFileDescriptor,
    private val onUnreachable: (Boolean) -> Unit,
    private val onFailure: () -> Unit,
) {
    private val resolver = FamilyResolver()
    private val answerer =
        DnsAnswerer(Rules(BlockList.read(context.assets.open("blocklist.bin"))), resolver, ::track)
    private val stopPipe = Os.pipe()
    private val failures = AtomicInteger()
    private val writeLock = Any()
    private var closed = false // guarded by writeLock
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = resolver.onNetworkChanged()
    }
    private val thread = Thread(::run, "faraj-dns")

    fun start() {
        connectivity.registerDefaultNetworkCallback(networkCallback)
        thread.start()
    }

    fun close() {
        connectivity.unregisterNetworkCallback(networkCallback)
        // Closing a descriptor doesn't wake a waiting thread, so signal it instead.
        Os.close(stopPipe[1])
        thread.join(1_000)
        synchronized(writeLock) {
            closed = true
            vpn.close()
        }
        Os.close(stopPipe[0])
        resolver.close()
    }

    private fun run() {
        val buffer = ByteArray(MTU)
        val input = pollFor(vpn.fileDescriptor)
        val stop = pollFor(stopPipe[0])
        try {
            while (true) {
                Os.poll(arrayOf(input, stop), -1)
                if (stop.revents.toInt() != 0) return
                if (input.revents.toInt() and OsConstants.POLLIN == 0) return
                val length = try {
                    Os.read(vpn.fileDescriptor, buffer, 0, buffer.size)
                } catch (e: ErrnoException) {
                    if (e.errno == OsConstants.EAGAIN || e.errno == OsConstants.EINTR) continue
                    throw e
                }
                UdpPacket.parse(buffer, length)?.let(::handle)
            }
        } catch (e: ErrnoException) {
            Log.e(TAG, "Tunnel failed", e)
            onFailure()
        }
    }

    private fun pollFor(descriptor: FileDescriptor) = StructPollfd().apply {
        fd = descriptor
        events = OsConstants.POLLIN.toShort()
    }

    private fun handle(packet: UdpPacket) {
        if (packet.targetPort != 53) return
        val query = DnsQuery.parse(packet.payload) ?: return
        answerer.answer(query) { reply(packet, it) }
    }

    /** Several failures in a row mean this network blocks the filter, or there is no internet. */
    private fun track(success: Boolean) {
        val unreachable = if (success) {
            failures.set(0)
            false
        } else failures.incrementAndGet() >= MAX_FAILURES
        synchronized(writeLock) {
            if (!closed && (success || unreachable)) {
                onUnreachable(unreachable)
            }
        }
    }

    private fun reply(query: UdpPacket, answer: ByteArray) {
        if (answer.size > MTU - 28) return
        val bytes = query.replyWith(answer).toBytes()
        synchronized(writeLock) {
            if (closed) return
            try {
                Os.write(vpn.fileDescriptor, bytes, 0, bytes.size)
            } catch (e: ErrnoException) {
                Log.w(TAG, "Reply dropped", e)
            } catch (e: IOException) {
                Log.w(TAG, "Reply dropped", e)
            }
        }
    }

    companion object {
        private const val TAG = "FarajDns"
        private const val MAX_FAILURES = 5

        /** Large enough for any DNS answer in one piece. */
        const val MTU = 16_384
    }
}
