package com.idepixel.common.animation

import java.awt.Color
import java.awt.image.BufferedImage

object BuiltInAnimations {
    private val palette = arrayOf(Color(0, 0, 0, 0), Color(42, 54, 82), Color(113, 177, 201), Color(239, 205, 133), Color(255, 255, 255))
    private val sprite = arrayOf(
        "................",
        "......2222......",
        ".....233332.....",
        "....23333332....",
        "....21133112....",
        "....23333332....",
        ".....222222.....",
        "...2222222222...",
        "..223333333322..",
        "..222222222222..",
        "....22....22....",
        "....22....22....",
        "...222....222...",
        "................"
    )

    fun all(): List<AnimationClip> = listOf(
        AnimationClip("Idle", listOf(frame(0), frame(1))),
        AnimationClip("Wave", listOf(frame(0), frame(2), frame(0)))
    )

    private fun frame(pose: Int): AnimationFrame {
        val image = BufferedImage(16, 14, BufferedImage.TYPE_INT_ARGB)
        sprite.forEachIndexed { y, row -> row.forEachIndexed { x, char ->
            if (char != '.') image.setRGB(x, y + if (pose == 1) 1 else 0, palette[char.digitToInt()].rgb)
        } }
        if (pose == 2) {
            image.setRGB(12, 5, palette[2].rgb)
            image.setRGB(13, 4, palette[2].rgb)
            image.setRGB(14, 3, palette[2].rgb)
        }
        return AnimationFrame(image, if (pose == 1) 450 else 300)
    }
}
