package com.idepixel.plugin.settings

data class PixelBuddySettings(
    var selectedAssetPath: String? = null,
    var speedMultiplier: Double = 1.0,
    var isPlaying: Boolean = true,
    var backgroundArgb: Int = DEFAULT_BACKGROUND_ARGB
) {
    fun normalize() {
        speedMultiplier = if (speedMultiplier.isFinite()) speedMultiplier.coerceIn(MIN_SPEED, MAX_SPEED) else DEFAULT_SPEED
    }

    companion object {
        const val MIN_SPEED = 0.25
        const val MAX_SPEED = 3.0
        const val DEFAULT_SPEED = 1.0
        const val DEFAULT_BACKGROUND_ARGB: Int = -14735818 // #FF1F2636
    }
}
