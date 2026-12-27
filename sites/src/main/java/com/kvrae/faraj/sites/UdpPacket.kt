package com.kvrae.faraj.sites

import java.nio.ByteBuffer

/** An IPv4 UDP packet, as read from the VPN interface. */
class UdpPacket(
    val source: ByteArray,
    val target: ByteArray,
    val sourcePort: Int,
    val targetPort: Int,
    val payload: ByteArray,
) {
    fun replyWith(payload: ByteArray) =
        UdpPacket(target, source, targetPort, sourcePort, payload)

    fun toBytes(): ByteArray {
        val total = 28 + payload.size
        val packet = ByteBuffer.allocate(total)
            .put(0x45).put(0).putShort(total.toShort())
            .putInt(0) // no fragmentation
            .put(64).put(17).putShort(0)
            .put(source).put(target)
            .putShort(sourcePort.toShort()).putShort(targetPort.toShort())
            .putShort((8 + payload.size).toShort())
            .putShort(0) // UDP checksums are optional in IPv4
            .put(payload)
        packet.putShort(10, checksum(packet.array(), 20))
        return packet.array()
    }

    companion object {
        /** Returns null for other protocols, fragments and damaged packets. */
        fun parse(bytes: ByteArray, length: Int): UdpPacket? {
            if (length < 28 || bytes[0].toInt() shr 4 != 4 || bytes[9].toInt() != 17) return null
            if (bytes.u16(6) and 0x3FFF != 0) return null
            val ip = (bytes[0].toInt() and 0x0F) * 4
            if (ip < 20 || ip + 8 > length) return null
            val end = ip + bytes.u16(ip + 4)
            if (end < ip + 8 || end > length) return null
            return UdpPacket(
                bytes.copyOfRange(12, 16), bytes.copyOfRange(16, 20),
                bytes.u16(ip), bytes.u16(ip + 2), bytes.copyOfRange(ip + 8, end)
            )
        }

        internal fun checksum(bytes: ByteArray, length: Int): Short {
            var sum = 0
            for (i in 0 until length step 2) sum += bytes.u16(i)
            while (sum > 0xFFFF) sum = (sum and 0xFFFF) + (sum shr 16)
            return sum.inv().toShort()
        }
    }
}
