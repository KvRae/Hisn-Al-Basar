package com.kvrae.hisn.domain.settings

/** Whether Hisn looks as by day or by night. Until the user chooses, it goes with the phone. */
enum class Daylight {
    PHONE, DAY, NIGHT;

    fun isNight(phone: Boolean) = if (this == PHONE) phone else this == NIGHT

    /** The other one. Whoever is back at what the phone has, goes with the phone again. */
    fun turned(phone: Boolean): Daylight {
        val night = !isNight(phone)
        return if (night == phone) PHONE else if (night) NIGHT else DAY
    }
}
