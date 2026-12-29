package com.kvrae.hisn.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Where the opening comes out: the first [Arch] of the page behind it. Null once the app is open. */
val LocalGates = staticCompositionLocalOf<Gates?> { null }

class Gates {
    /** The page, without the zoom of the camera. */
    var page: LayoutCoordinates? = null
    private var arch by mutableStateOf<LayoutCoordinates?>(null)

    /** As long as the camera is on its way through it, the gate stands open. */
    var arriving by mutableStateOf(true)

    fun report(coordinates: LayoutCoordinates) {
        if (arch?.isAttached != true) arch = coordinates
    }

    suspend fun arrived() = snapshotFlow { arriving }.first { !it }

    /** The doorway on the page, or null if there is none within [timeoutMs] or it isn't wholly in sight. */
    suspend fun find(timeoutMs: Long): Rect? {
        val found = withTimeoutOrNull(timeoutMs) { snapshotFlow { arch }.first { it != null } } ?: return null
        val page = page?.takeIf { it.isAttached && found.isAttached } ?: return null
        val place = page.localBoundingBoxOf(found, clipBounds = false)
        val whole = Rect(0f, 0f, page.size.width.toFloat(), page.size.height.toFloat())
        return doorwayIn(place).takeIf { whole.contains(it.topLeft) && whole.contains(it.bottomRight) }
    }
}
