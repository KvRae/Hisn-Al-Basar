package com.kvrae.hisn.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HisnPagesTest {
    private val settings = "com.android.settings"
    private val installer = "com.google.android.packageinstaller"
    private val xiaomi = "com.miui.securitycenter"
    private val words = mapOf(
        Sign.NAME to setOf("hisn", "حصن"),
        Sign.DEACTIVATE_ADMIN to setOf("deactivate this device admin app"),
        Sign.UNINSTALL to setOf("uninstall"),
        Sign.FORCE_STOP to setOf("force stop"),
        Sign.UNINSTALL_QUESTION to setOf("do you want to uninstall this app?"),
        Sign.SERVICE_SWITCH to setOf("use hisn"),
        Sign.SERVICE_DESCRIPTION to setOf("lets hisn check the screen."),
    )

    private fun page(app: String, activity: String?, vararg texts: String) =
        HisnPages.find(app, activity, texts.asSequence(), words)

    @Test fun findsTheDeviceAdminPage() {
        val activity = "com.android.settings.applications.specialaccess.deviceadmin.DeviceAdminAdd"
        assertEquals(HisnPage.DEVICE_ADMIN, page(settings, activity, "Device admin app", "Hisn"))
        assertEquals(HisnPage.DEVICE_ADMIN, page(settings, null, "حصن", "Deactivate this device admin app"))
    }

    @Test fun findsAppInfo() {
        assertEquals(HisnPage.APP_INFO, page(settings, "$settings.applications.InstalledAppDetails", "Hisn"))
        assertEquals(HisnPage.APP_INFO, page(settings, "$settings.SubSettings", "Hisn", "Open", "UNINSTALL", "Force stop"))
        assertEquals(HisnPage.APP_INFO, page(xiaomi, "com.miui.appmanager.ApplicationsDetailsActivity", "حصن"))
    }

    @Test fun findsTheQuestionBeforeUninstalling() {
        assertEquals(HisnPage.UNINSTALL, page(installer, null, "Hisn", "Do you want to uninstall this app?"))
        assertEquals(HisnPage.UNINSTALL, page(installer, "com.android.packageinstaller.UninstallerActivity", "Hisn"))
    }

    @Test fun findsTheAccessibilityPage() {
        assertEquals(HisnPage.ACCESSIBILITY, page(settings, "$settings.SubSettings", "Hisn", "Use Hisn"))
        assertEquals(HisnPage.ACCESSIBILITY, page(settings, null, "Lets Hisn check\nthe screen."))
    }

    @Test fun leavesListsThatNameHisnAlone() {
        assertNull(page(settings, "$settings.SubSettings", "Apps", "Hisn", "Maps", "Camera"))
        assertNull(page(settings, "$settings.SubSettings", "Accessibility", "Downloaded apps", "Hisn", "Off"))
        assertNull(page(settings, "$settings.Settings\$DeviceAdminSettingsActivity", "Device admin apps", "Hisn"))
        assertNull("its notifications", page(settings, "$settings.SubSettings", "Hisn", "All Hisn notifications"))
        assertNull(page(xiaomi, "com.miui.permcenter.autostart.AutoStartManagementActivity", "Hisn"))
    }

    @Test fun leavesPagesOfOtherAppsAlone() {
        assertNull(page(settings, "$settings.applications.InstalledAppDetails", "Maps", "Uninstall", "Force stop"))
        assertNull(page(settings, "$settings.applications.InstalledAppDetails", "Hisn al-Muslim", "Uninstall", "Force stop"))
        assertNull(page(settings, "$settings.DeviceAdminAdd", "Find my phone", "Deactivate this device admin app"))
        assertNull(page(settings, "$settings.SubSettings", "TalkBack", "Use TalkBack"))
        assertNull(page(installer, null, "Maps", "Do you want to uninstall this app?"))
    }

    @Test fun leavesUpdatingHisnAlone() =
        assertNull(page(installer, "com.android.packageinstaller.PackageInstallerActivity", "Hisn", "Do you want to update this app?"))

    @Test fun neverLooksAtOtherApps() {
        for (app in listOf("com.android.phone", "com.android.dialer", "com.kvrae.hisn", "com.android.chrome", "com.android.vending")) {
            assertNull(page(app, "$app.DeviceAdminAdd", "Hisn", "Uninstall", "Force stop", "Use Hisn"))
            assertFalse(app in HisnPages.APPS)
        }
    }

    @Test fun doesNothingWhenThePhoneTellsNothing() {
        assertNull(page(settings, null))
        assertNull(HisnPages.find(settings, null, sequenceOf("", "Hisn"), mapOf(Sign.SERVICE_SWITCH to emptySet())))
    }

    @Test fun readsNoFurtherThanNeeded() {
        val texts = sequence {
            yield("Use Hisn")
            error("read on")
        }
        assertEquals(HisnPage.ACCESSIBILITY, HisnPages.find(settings, null, texts, words))
    }

    @Test fun comparesWithoutInvisibleMarks() {
        assertEquals("use hisn", HisnPages.plain(" \u2068Use\u00A0\u200FHisn\u2069 "))
        assertTrue(HisnPages.plain("\u200F").isEmpty())
    }
}
