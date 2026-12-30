package com.kvrae.hisn.restart

/** Android's list of the accessibility services that are on. Those of other apps must stay as they are. */
class ServiceList(private val text: String?) {
    private val names get() = text.orEmpty().split(':').filter { it.isNotBlank() && it != "null" }

    /** [isOurs] recognises a name, because Android writes the same one in a long and in a short form. */
    fun with(ours: String, isOurs: (String) -> Boolean) = (names.filterNot(isOurs) + ours).joinToString(":")

    fun without(isOurs: (String) -> Boolean) = names.filterNot(isOurs).joinToString(":")
}
