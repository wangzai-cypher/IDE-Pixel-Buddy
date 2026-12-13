package com.idepixel.plugin.ui

import com.idepixel.common.animation.AnimationClip
import com.idepixel.common.animation.AnimationFrame
import com.idepixel.common.animation.BuiltInAnimations
import com.idepixel.plugin.settings.PixelBuddySettings
import java.nio.file.Path
import javax.swing.Timer

class PixelBuddyController(
    private val settings: PixelBuddySettings,
    private val canvas: PixelCanvas,
    private val onStatus: (String) -> Unit
) {
    private val builtIns = BuiltInAnimations.all()
    private var builtInIndex = 0
    private var clip: AnimationClip = builtIns.first()
    private var frameIndex = 0
    private var toolWindowVisible = true
    private val timer = Timer(clip.frames.first().delayMillis) { advance() }

    init {
        canvas.setBackgroundArgb(settings.backgroundArgb)
        canvas.setFrame(clip.frames.first())
        setSpeed(settings.speedMultiplier)
        if (settings.isPlaying) play()
    }

    fun restoreAsset(loaded: AnimationClip) {
        showClip(loaded)
    }

    fun restoreImportedAnimation(loaded: AnimationClip) {
        showClip(loaded)
    }

    fun clearInvalidAsset() {
        settings.selectedAssetPath = null
        settings.selectedAssetPaths.clear()
        settings.selectedAssetMode = PixelBuddySettings.ASSET_MODE_SINGLE
        onStatus("素材路径无效，已继续使用内置动画")
    }

    fun play() {
        settings.isPlaying = true
        if (toolWindowVisible) timer.start()
        onStatus("播放中")
    }

    fun pause() {
        settings.isPlaying = false
        timer.stop()
        onStatus("已暂停")
    }

    fun nextAnimation() {
        builtInIndex = (builtInIndex + 1) % builtIns.size
        clip = builtIns[builtInIndex]
        settings.selectedAssetPath = null
        settings.selectedAssetPaths.clear()
        settings.selectedAssetMode = PixelBuddySettings.ASSET_MODE_SINGLE
        frameIndex = 0
        showFrame()
        onStatus(clip.name)
    }

    fun setAsset(loaded: AnimationClip, path: Path) {
        settings.selectedAssetMode = PixelBuddySettings.ASSET_MODE_SINGLE
        settings.selectedAssetPath = path.toAbsolutePath().toString()
        settings.selectedAssetPaths.clear()
        showClip(loaded)
        onStatus("已载入 ${path.fileName}")
    }

    fun setPngSequence(loaded: AnimationClip, paths: List<Path>) {
        settings.selectedAssetMode = PixelBuddySettings.ASSET_MODE_SEQUENCE
        settings.selectedAssetPath = null
        settings.selectedAssetPaths = paths.map { it.toAbsolutePath().toString() }.toMutableList()
        showClip(loaded)
        onStatus("已载入 PNG 帧序列（${paths.size} 帧）")
    }

    fun setSpriteSheet(loaded: AnimationClip, path: Path, columns: Int, rows: Int, frameDelayMillis: Int) {
        settings.selectedAssetMode = PixelBuddySettings.ASSET_MODE_SPRITE_SHEET
        settings.selectedAssetPath = path.toAbsolutePath().toString()
        settings.selectedAssetPaths.clear()
        settings.spriteSheetColumns = columns
        settings.spriteSheetRows = rows
        settings.spriteSheetFrameDelayMillis = frameDelayMillis
        showClip(loaded)
        onStatus("已载入 PNG 精灵图（${loaded.frames.size} 帧）")
    }

    fun setSpeed(multiplier: Double) {
        settings.speedMultiplier = if (multiplier.isFinite()) multiplier.coerceIn(PixelBuddySettings.MIN_SPEED, PixelBuddySettings.MAX_SPEED) else PixelBuddySettings.DEFAULT_SPEED
        timer.initialDelay = (clip.frames[frameIndex].delayMillis / settings.speedMultiplier).toInt().coerceAtLeast(20)
        timer.delay = timer.initialDelay
    }

    fun setBackgroundArgb(argb: Int) {
        settings.backgroundArgb = argb
        canvas.setBackgroundArgb(argb)
    }

    fun dispose() = timer.stop()

    fun setToolWindowVisible(visible: Boolean) {
        toolWindowVisible = visible
        if (visible && settings.isPlaying) timer.start() else timer.stop()
    }

    private fun advance() {
        frameIndex = (frameIndex + 1) % clip.frames.size
        showFrame()
    }

    private fun showClip(loaded: AnimationClip) {
        clip = loaded
        frameIndex = 0
        showFrame()
    }

    private fun showFrame() {
        val frame: AnimationFrame = clip.frames[frameIndex]
        canvas.setFrame(frame)
        timer.initialDelay = (frame.delayMillis / settings.speedMultiplier).toInt().coerceAtLeast(20)
        timer.delay = timer.initialDelay
    }
}
