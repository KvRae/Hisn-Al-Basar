package com.kvrae.hisn.setup

import android.content.Context
import android.os.Build
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.setup.BatteryRoute
import com.kvrae.hisn.domain.setup.SetupStep

/** One thing to tap in the phone's settings, in the phone's own words where it tells them. */
data class GuideTap(val text: String, val kind: Kind = Kind.ENTRY) {
    enum class Kind { ENTRY, APP, SWITCH }
}

/** What to tap for [step] once the settings are open. Empty: its own page shows that already. */
fun guideFor(step: SetupStep, context: Context): List<GuideTap> {
    val words = context.inPhoneLanguage()
    val app = GuideTap(words.getString(R.string.app_name), GuideTap.Kind.APP)
    return when (step) {
        SetupStep.BATTERY -> batteryGuide(context, app)
        SetupStep.AUTOSTART -> listOf(app.copy(kind = GuideTap.Kind.SWITCH))
        SetupStep.NOTIFICATIONS -> listOf(GuideTap(words.getString(R.string.guide_notifications), GuideTap.Kind.SWITCH))
        SetupStep.ACCESSIBILITY, SetupStep.SCREEN_CAPTURE -> emptyList()
    }
}

private fun batteryGuide(context: Context, app: GuideTap): List<GuideTap> {
    val words = context.inPhoneLanguage()
    val settings = context.phoneSettingsTexts()
    fun tap(name: String, otherwise: Int) = GuideTap(settings?.text(name) ?: words.getString(otherwise))
    return when (SetupScreens.batteryRoute(context)) {
        BatteryRoute.XIAOMI_PAGE -> listOf(
            GuideTap(
                context.textsOf(XIAOMI_BATTERY)?.text("config_no_restrict_title", from = XIAOMI_BATTERY)
                    ?: words.getString(R.string.guide_no_restrictions)
            )
        )
        // Samsung's words differ from those Android brings along.
        BatteryRoute.APP_INFO -> listOf(
            GuideTap(words.getString(R.string.guide_battery)), GuideTap(words.getString(R.string.guide_samsung_unrestricted))
        )
        BatteryRoute.APP_PAGES -> listOf(
            app,
            tap("manager_battery_usage_allow_background_usage_title", R.string.guide_background),
            tap("manager_battery_usage_unrestricted_title", R.string.guide_unrestricted),
        )
        BatteryRoute.OLD_LIST -> listOf(
            tap("high_power_filter_on", R.string.guide_not_optimized),
            tap("filter_all_apps", R.string.guide_all_apps),
            app,
            tap("ignore_optimizations_on", R.string.guide_dont_optimize),
        )
    }
}

/** What the phone's search finds the battery list by. */
fun nameOfBatteryList(context: Context): String =
    context.phoneSettingsTexts()?.text("high_power_apps") ?: context.inPhoneLanguage().getString(R.string.guide_battery_list)

/** These stop apps by one more switch, which no app can read. */
val isHuawei get() = Build.MANUFACTURER.lowercase() in setOf("huawei", "honor")

internal const val XIAOMI_BATTERY = "com.miui.powerkeeper"
