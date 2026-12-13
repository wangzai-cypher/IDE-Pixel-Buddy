package com.idepixel.plugin.ui

import com.idepixel.common.animation.AnimationFrame
import java.awt.Color
import java.awt.Dimension
import java.awt.RenderingHints
import javax.swing.JComponent

class PixelCanvas : JComponent() {
    private var frame: AnimationFrame? = null

    init {
        preferredSize = Dimension(260, 240)
        background = Color(31, 38, 54)
        isOpaque = true
    }

    fun setFrame(frame: AnimationFrame) {
        this.frame = frame
        repaint()
    }

    override fun paintComponent(graphics: java.awt.Graphics) {
        super.paintComponent(graphics)
        val current = frame ?: return
        val g = graphics.create() as java.awt.Graphics2D
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
        val scale = minOf(width.toDouble() / current.image.width, height.toDouble() / current.image.height).coerceAtLeast(1.0)
        val w = (current.image.width * scale).toInt()
        val h = (current.image.height * scale).toInt()
        g.drawImage(current.image, (width - w) / 2, (height - h) / 2, w, h, null)
        g.dispose()
    }
}
