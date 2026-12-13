package com.idepixel.common.animation

import java.awt.image.BufferedImage

data class AnimationFrame(val image: BufferedImage, val delayMillis: Int) {
    init {
        require(delayMillis in MIN_FRAME_DELAY_MILLIS..MAX_FRAME_DELAY_MILLIS) {
            "Frame delay must be between $MIN_FRAME_DELAY_MILLIS and $MAX_FRAME_DELAY_MILLIS ms"
        }
    }

    companion object {
        const val MIN_FRAME_DELAY_MILLIS = 20
        const val MAX_FRAME_DELAY_MILLIS = 10_000
    }
}

data class AnimationClip(val name: String, val frames: List<AnimationFrame>) {
    init {
        require(name.isNotBlank()) { "Animation name cannot be blank" }
        require(frames.isNotEmpty()) { "Animation must contain at least one frame" }
    }
}

class AssetLoadException(message: String, cause: Throwable? = null) : Exception(message, cause)
