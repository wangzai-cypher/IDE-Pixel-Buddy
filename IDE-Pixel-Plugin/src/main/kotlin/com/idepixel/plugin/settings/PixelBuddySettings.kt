package com.idepixel.plugin.settings

data class PixelBuddySettings(
    var selectedAssetPath: String? = null,
    var speedMultiplier: Double = 1.0,
    var isPlaying: Boolean = true,
    var backgroundArgb: Int = DEFAULT_BACKGROUND_ARGB,
    var selectedAssetMode: String = ASSET_MODE_SINGLE,
    var selectedAssetPaths: MutableList<String> = mutableListOf(),
    var spriteSheetColumns: Int = 1,
    var spriteSheetRows: Int = 1,
    var spriteSheetFrameDelayMillis: Int = DEFAULT_ASSET_FRAME_DELAY_MILLIS
) {
    fun normalize() {
        speedMultiplier = if (speedMultiplier.isFinite()) speedMultiplier.coerceIn(MIN_SPEED, MAX_SPEED) else DEFAULT_SPEED
        selectedAssetMode = selectedAssetMode.takeIf { it in ASSET_MODES } ?: ASSET_MODE_SINGLE
        selectedAssetPaths = selectedAssetPaths.take(MAX_ASSET_FRAMES).toMutableList()
        spriteSheetColumns = spriteSheetColumns.coerceIn(1, MAX_ASSET_FRAMES)
        spriteSheetRows = spriteSheetRows.coerceIn(1, MAX_ASSET_FRAMES)
        spriteSheetFrameDelayMillis = spriteSheetFrameDelayMillis.coerceIn(MIN_ASSET_FRAME_DELAY_MILLIS, MAX_ASSET_FRAME_DELAY_MILLIS)
    }

    companion object {
        const val MIN_SPEED = 0.25
        const val MAX_SPEED = 3.0
        const val DEFAULT_SPEED = 1.0
        const val DEFAULT_BACKGROUND_ARGB: Int = -14735818 // #FF1F2636
        const val ASSET_MODE_SINGLE = "single"
        const val ASSET_MODE_SEQUENCE = "sequence"
        const val ASSET_MODE_SPRITE_SHEET = "spriteSheet"
        const val DEFAULT_ASSET_FRAME_DELAY_MILLIS = 100
        const val MIN_ASSET_FRAME_DELAY_MILLIS = 20
        const val MAX_ASSET_FRAME_DELAY_MILLIS = 10_000
        const val MAX_ASSET_FRAMES = 240
        private val ASSET_MODES = setOf(ASSET_MODE_SINGLE, ASSET_MODE_SEQUENCE, ASSET_MODE_SPRITE_SHEET)
    }
}
