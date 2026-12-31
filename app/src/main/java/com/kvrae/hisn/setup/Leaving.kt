package com.kvrae.hisn.setup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.kvrae.hisn.MainActivity
import com.kvrae.hisn.R

/**
 * The page before uninstalling. Android tells no app that it is about to be removed, so we offer the page
 * where many people start: in the menu of the app's icon.
 */
object Leaving {
    const val EXTRA = "leaving"

    fun page(context: Context): Intent =
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(EXTRA, true)

    /** Call again when the language changes. */
    fun offerShortcut(context: Context) {
        val shortcut = ShortcutInfoCompat.Builder(context, "leaving")
            .setShortLabel(context.getString(R.string.leave_shortcut))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(page(context)).build()
        ShortcutManagerCompat.setDynamicShortcuts(context, listOf(shortcut))
    }

    /** Android's own question. */
    fun uninstall(context: Context) =
        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", context.packageName, null)))
}
