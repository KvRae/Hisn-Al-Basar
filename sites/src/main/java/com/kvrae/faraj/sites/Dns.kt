package com.kvrae.faraj.sites

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

const val TYPE_A = 1
const val TYPE_AAAA = 28

/** A DNS query with exactly one question. [questionEnd] is the offset just after the question. */
class DnsQuery private constructor(
    val bytes: ByteArray,
    val host: String,
    val type: Int,
    private val questionEnd: Int,
) {
    /** A reply without answers: 0 = no records, 2 = server failure, 3 = no such domain. */
    fun reply(code: Int): ByteArray = header(code, answers = 0) + question()

    /** Answers this query with [addresses], which must fit the query type. */
    fun replyWith(addresses: List<ByteArray>, ttl: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(header(code = 0, answers = addresses.size))
        out.write(question())
        for (address in addresses) {
            val record = ByteBuffer.allocate(12 + address.size)
                .putShort(0xC00C.toShort()) // pointer to the name in the question
                .putShort(type.toShort()).putShort(1).putInt(ttl)
                .putShort(address.size.toShort()).put(address)
            out.write(record.array())
        }
        return out.toByteArray()
    }

    /** The same query for another host, without any extra records. */
    fun forHost(other: String): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(ByteBuffer.allocate(12).put(bytes, 0, 2).putShort(0x0100).putShort(1).array())
        for (label in other.split('.')) {
            out.write(label.length)
            out.write(label.toByteArray(Charsets.US_ASCII))
        }
        out.write(0)
        out.write(bytes, questionEnd - 4, 4)
        return out.toByteArray()
    }

    private fun question() = bytes.copyOfRange(12, questionEnd)

    private fun header(code: Int, answers: Int): ByteArray {
        val recursionDesired = bytes[2].toInt() and 0x01
        return ByteBuffer.allocate(12).put(bytes, 0, 2)
            .put((0x80 or recursionDesired).toByte()).put((0x80 or code).toByte())
            .putShort(1).putShort(answers.toShort()).array()
    }

    companion object {
        /** Returns null for anything that isn't an ordinary single-question query. */
        fun parse(bytes: ByteArray): DnsQuery? {
            if (bytes.size < 17 || bytes[2].toInt() and 0xF8 != 0 || bytes.u16(4) != 1) return null
            val labels = mutableListOf<String>()
            var at = 12
            while (true) {
                val length = bytes.getOrNull(at)?.toInt()?.and(0xFF) ?: return null
                at++
                if (length == 0) break
                if (length > 63 || at + length > bytes.size) return null
                labels += String(bytes, at, length, Charsets.ISO_8859_1).lowercase()
                at += length
            }
            if (at + 4 > bytes.size) return null
            return DnsQuery(bytes, labels.joinToString("."), bytes.u16(at), at + 4)
        }
    }
}

/** The addresses in a DNS [response] that match [type] (A or AAAA). Empty if it is malformed. */
fun addressesIn(response: ByteArray, type: Int): List<ByteArray> {
    if (response.size < 12) return emptyList()
    val found = mutableListOf<ByteArray>()
    var at = 12
    repeat(response.u16(4)) { at = skipName(response, at) + 4 }
    repeat(response.u16(6)) {
        at = skipName(response, at)
        if (at + 10 > response.size) return found
        val length = response.u16(at + 8)
        val data = at + 10
        if (data + length > response.size) return found
        val expected = if (type == TYPE_A) 4 else 16
        if (response.u16(at) == type && length == expected) {
            found += response.copyOfRange(data, data + length)
        }
        at = data + length
    }
    return found
}

private fun skipName(bytes: ByteArray, start: Int): Int {
    var at = start
    while (at < bytes.size) {
        val length = bytes[at].toInt() and 0xFF
        if (length == 0) return at + 1
        if (length >= 0xC0) return at + 2
        at += length + 1
    }
    return bytes.size
}

internal fun ByteArray.u16(at: Int) =
    (this[at].toInt() and 0xFF shl 8) or (this[at + 1].toInt() and 0xFF)
