package com.kvrae.hisn.domain.setup

import com.kvrae.hisn.domain.settings.Settings

/** What protection is made of. Only [SCREEN] is needed to begin; the others can be added at any time, in this order. */
enum class Layer(val step: SetupStep? = null) {
    SCREEN, WARNING(SetupStep.NOTIFICATIONS), BATTERY(SetupStep.BATTERY), START(SetupStep.AUTOSTART), PEOPLE, WAIT, LOCK
}

/** How the user stands, in words. */
enum class Stage { NONE, BEGINNING, GROWING, STRONG, FULL }

/** Which of the [layers] that this phone offers are [done]. */
data class Strength(val layers: List<Layer>, val done: Set<Layer>) {
    /** Nothing protects without the first layer, whatever else is on. */
    val level get() = if (Layer.SCREEN in done) done.size else 0

    /** From 0, not protected, to 1, every layer is on. */
    val share get() = level.toFloat() / layers.size

    /** What to add next, or null if nothing is left. */
    val next get() = layers.firstOrNull { it !in done }

    val stage get() = when {
        level == 0 -> Stage.NONE
        next == null -> Stage.FULL
        share < .4f -> Stage.BEGINNING
        share < .7f -> Stage.GROWING
        else -> Stage.STRONG
    }

    companion object {
        /** [steps] are the ones this phone needs, of which some are still open ([isOpen]). */
        fun of(
            settings: Settings, steps: List<SetupStep>, canBlur: Boolean, hasLock: Boolean, isOpen: (SetupStep) -> Boolean,
        ): Strength {
            val layers = Layer.entries.filter {
                when (it) {
                    Layer.PEOPLE -> canBlur
                    Layer.LOCK -> hasLock
                    else -> it.step == null || it.step in steps
                }
            }
            return Strength(layers, layers.filterTo(mutableSetOf()) { layer ->
                when (layer) {
                    Layer.SCREEN -> settings.enabled && steps.none { it.required && isOpen(it) }
                    Layer.PEOPLE -> settings.blurPeople
                    Layer.WAIT -> settings.waitHours != 0
                    Layer.LOCK -> settings.strongLock
                    else -> layer.step?.let(isOpen) == false
                }
            })
        }
    }
}
