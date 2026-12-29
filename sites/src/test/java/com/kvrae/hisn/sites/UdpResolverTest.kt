package com.kvrae.hisn.sites

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.DataInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class UdpResolverTest {
    private val here = InetAddress.getLoopbackAddress()
    private val query = query("example.com")
    private val answer = query.clone().also { it[2] = 0x81.toByte() }

    /** A DNS server on this computer that sends [replies] to one question. */
    private fun serve(vararg replies: ByteArray) = DatagramSocket(0, here).also { server ->
        thread {
            val asked = DatagramPacket(ByteArray(512), 512)
            server.receive(asked)
            for (reply in replies) server.send(DatagramPacket(reply, reply.size, asked.socketAddress))
        }
    }

    private fun ask(port: Int, servers: List<InetAddress> = listOf(here)): ByteArray? {
        val result = CompletableFuture<ByteArray?>()
        val resolver = UdpResolver(port) { servers }
        resolver.resolve(query) { result.complete(it) }
        return result.get(10, TimeUnit.SECONDS).also { resolver.close() }
    }

    @Test fun passesTheAnswerOn() = serve(answer).use { assertArrayEquals(answer, ask(it.localPort)) }

    @Test fun ignoresAnswersToOtherQuestions() {
        val other = answer.clone().also { it[0] = 0x55 }
        serve(other, answer).use { assertArrayEquals(answer, ask(it.localPort)) }
    }

    @Test fun asksForLongAnswersAgain() {
        val cut = answer.clone().also { it[2] = 0x83.toByte() }
        val long = answer + ByteArray(3_000)
        serve(cut).use { udp ->
            ServerSocket(udp.localPort, 1, here).use { tcp ->
                thread {
                    tcp.accept().use { socket ->
                        val input = DataInputStream(socket.getInputStream())
                        input.readFully(ByteArray(input.readUnsignedShort()))
                        socket.getOutputStream().write(byteArrayOf((long.size shr 8).toByte(), long.size.toByte()) + long)
                    }
                }
                assertArrayEquals(long, ask(udp.localPort))
            }
        }
    }

    @Test fun failsWithoutANetwork() = assertNull(ask(53, servers = emptyList()))
}
