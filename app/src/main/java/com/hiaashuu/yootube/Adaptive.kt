package com.hiaashuu.yootube

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

@Immutable
data class WindowLayout(

    val wide: Boolean = false,

    val foldX: Float? = null,

    val tabletopY: ClosedFloatingPointRange<Float>? = null,

    val tv: Boolean = false,
)

val WideWindow: Dp = 600.dp

val LocalWindowLayout = compositionLocalOf { WindowLayout() }

@Composable
fun rememberWindowLayout(activity: Activity): WindowLayout {
    val config = LocalConfiguration.current
    val wide = config.screenWidthDp >= WideWindow.value
    val flow = remember(activity) { WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity) }
    val info by flow.collectAsState(initial = null)
    val fold = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
    val tv = remember(activity) { activity.isTv() }
    return remember(wide, fold, tv) {
        val b = fold?.bounds
        WindowLayout(
            wide = wide,
            foldX = if (wide && fold?.orientation == FoldingFeature.Orientation.VERTICAL && b != null) b.exactCenterX() else null,
            tabletopY = if (fold?.state == FoldingFeature.State.HALF_OPENED && fold.orientation == FoldingFeature.Orientation.HORIZONTAL && b != null) {
                b.top.toFloat()..b.bottom.toFloat()
            } else null,
            tv = tv,
        )
    }
}

fun Context.isTv(): Boolean =
    (getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

fun Activity.screenSides(): Pair<Int, Int> {
    val (w, h) = if (Build.VERSION.SDK_INT >= 30) {
        windowManager.maximumWindowMetrics.bounds.let { it.width() to it.height() }
    } else {
        android.graphics.Point().also { @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealSize(it) }.let { it.x to it.y }
    }
    return minOf(w, h) to maxOf(w, h)
}

fun Activity.turnedSideways(): Boolean {
    val rotation = if (Build.VERSION.SDK_INT >= 30) display?.rotation else @Suppress("DEPRECATION") windowManager.defaultDisplay.rotation
    return rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
}

fun Activity.onLargeScreen(): Boolean = isTv() || screenSides().first / resources.displayMetrics.density >= WideWindow.value

val SquareScreenRatio = 4f / 3f

fun Activity.onSquareScreen(): Boolean = screenSides().let { (short, long) -> short > 0 && long <= short * SquareScreenRatio + 0.5f }
