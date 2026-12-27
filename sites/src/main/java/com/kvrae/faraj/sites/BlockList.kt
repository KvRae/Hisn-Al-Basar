package com.kvrae.faraj.sites

import java.io.InputStream
import java.nio.ByteBuffer

/** Adult domains, stored as sorted 64-bit hashes (built by tools/build_blocklist.py). */
class BlockList(private val hashes: LongArray) {

    /** True if [host], or any parent domain of it, is an adult site. [host] must be lower case. */
    fun blocks(host: String): Boolean {
        if (host.substringAfterLast('.') in ADULT_TLDS) return true
        if (KEYWORDS.any { it in host }) return true
        var name = host
        while ('.' in name) {
            if (hashes.binarySearch(hash(name)) >= 0) return true
            name = name.substringAfter('.')
        }
        return false
    }

    companion object {
        private val ADULT_TLDS = setOf("xxx", "porn", "adult", "sex")

        /** Only words that practically never appear in an innocent domain ("sex" does: Essex). */
        private val KEYWORDS = listOf("porn", "xvideo", "xnxx", "xhamster", "hentai", "redtube")

        fun read(stream: InputStream): BlockList {
            val buffer = ByteBuffer.wrap(stream.use { it.readBytes() }).asLongBuffer()
            return BlockList(LongArray(buffer.remaining()).also { buffer.get(it) })
        }

        /** 64-bit FNV-1a. */
        fun hash(text: String): Long {
            var value = -0x340d631b7bdddcdbL
            for (c in text) value = (value xor c.code.toLong()) * 0x100000001b3L
            return value
        }
    }
}
