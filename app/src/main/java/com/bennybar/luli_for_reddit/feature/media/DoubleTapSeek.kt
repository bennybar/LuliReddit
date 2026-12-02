package com.bennybar.luli_for_reddit.feature.media

/**
 * Double tap to seek in the full-screen video (#379), as video players do: the
 * left third goes back, the right third forward, the middle zooms as before.
 */
internal enum class TapZone { Back, Middle, Forward }

internal fun tapZone(x: Float, width: Float): TapZone = when {
    width <= 0f -> TapZone.Middle
    x < width / 3f -> TapZone.Back
    x > width * 2f / 3f -> TapZone.Forward
    else -> TapZone.Middle
}

/** The "−10 s" / "+10 s" shown on that side: [seconds] is the total of the taps in a row. */
internal data class SeekFlash(val zone: TapZone, val seconds: Int, val at: Long)

internal const val SEEK_STEP_SECONDS = 10

/** Taps closer together than this, on the same side, add up (10, 20, 30 s). */
internal const val SEEK_CHAIN_MS = 800L

/** The flash after one more seek in [zone] at [now]. */
internal fun nextSeek(prev: SeekFlash?, zone: TapZone, now: Long): SeekFlash =
    if (prev != null && prev.zone == zone && now - prev.at <= SEEK_CHAIN_MS) {
        prev.copy(seconds = prev.seconds + SEEK_STEP_SECONDS, at = now)
    } else {
        SeekFlash(zone, SEEK_STEP_SECONDS, now)
    }

/** Whether a single tap at [now] in [zone] carries on a run of seeks (instead of toggling the controls). */
internal fun continuesSeek(prev: SeekFlash?, zone: TapZone, now: Long): Boolean =
    prev != null && zone != TapZone.Middle && prev.zone == zone && now - prev.at <= SEEK_CHAIN_MS
