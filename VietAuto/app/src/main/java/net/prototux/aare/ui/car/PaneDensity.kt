package net.prototux.aare.ui.car

import kotlin.math.roundToInt

internal val portraitVideoApps = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
    "com.zhiliaoapp.musically.go", "com.ss.android.ugc.tiktok.lite")

// Leave room for a compact Android layout on narrow displays, within the helper's DPI floor.
internal fun paneDpi(width: Int, height: Int, carDpi: Int): Int =
    minOf(carDpi, width * 160 / 360, height * 160 / 320).coerceAtLeast(120)

// Keep the video feed near a phone layout even when the car's own density is very low.
internal fun displayDpi(w: Int, h: Int, carDpi: Int, pkg: String): Int =
    if (pkg in portraitVideoApps) minOf(w * 160 / 384, h * 160 / 640).coerceIn(120, 480)
    else paneDpi(w, h, carDpi)

// At 120 dpi a 360 x 320 dp layout needs at least 270 x 240 pixels.
internal fun paneBuffer(w: Int, h: Int, pkg: String = "", phoneDpi: Int = 160): Pair<Int, Int> {
    // Some feed controls use the phone's density even on a secondary display.
    // Render at phone resolution and let TextureView downsample the whole frame.
    if (pkg in portraitVideoApps && w > 0 && h > 0) {
        val width = (phoneDpi.coerceIn(160, 450) * 384 / 160).coerceAtLeast(w).coerceAtMost(1080)
        return width to (width.toFloat() * h / w).roundToInt().coerceIn(1, 2160)
    }
    val scale = maxOf(1f, 270f / w, 240f / h).coerceAtMost(2f)
    return (w * scale).roundToInt() to (h * scale).roundToInt()
}
