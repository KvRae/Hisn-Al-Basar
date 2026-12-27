package com.kvrae.faraj.sites

import java.nio.ByteBuffer

/** A raw DNS query, as Android sends it. */
internal fun query(host: String, type: Int = TYPE_A): ByteArray {
    val name = host.split('.').fold(ByteArray(0)) { all, label ->
        all + label.length.toByte() + label.toByteArray()
    } + 0
    return ByteBuffer.allocate(12 + name.size + 4)
        .putShort(0x1234).putShort(0x0100).putShort(1).putShort(0).putInt(0)
        .put(name).putShort(type.toShort()).putShort(1).array()
}
