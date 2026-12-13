package com.idepixel.plugin.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.idepixel.assets.AssetLoader
import com.idepixel.common.animation.AnimationClip
import com.idepixel.plugin.settings.PixelBuddySettings
import com.idepixel.plugin.settings.PixelBuddySettingsService
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import java.awt.GridLayout
import java.nio.file.Path
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JSlider
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel
import java.util.concurrent.atomic.AtomicBoolean

class PixelBuddyPanel(private val project: Project) : JPanel(BorderLayout()), Disposable {
    private val settings = service<PixelBuddySettingsService>().state
    private val canvas = PixelCanvas()
    private val status = JLabel("就绪")
    private val controller = PixelBuddyController(settings, canvas) { status.text = it }
    private val disposed = AtomicBoolean(false)

    init {
        val toolbar = JPanel()
        toolbar.add(JButton(if (settings.isPlaying) "暂停" else "播放").apply {
            addActionListener {
                if (settings.isPlaying) controller.pause() else controller.play()
                text = if (settings.isPlaying) "暂停" else "播放"
            }
        })
        toolbar.add(JButton("切换动画").apply { addActionListener { controller.nextAnimation() } })
        toolbar.add(JButton("导入动画").apply { addActionListener { chooseAsset() } })
        toolbar.add(JButton("设置").apply { addActionListener { showSettingsDialog() } })
        add(toolbar, BorderLayout.NORTH)
        add(canvas, BorderLayout.CENTER)
        add(status, BorderLayout.SOUTH)
        restoreSavedAsset()
    }

    override fun dispose() {
        disposed.set(true)
        controller.dispose()
    }

    fun setToolWindowVisible(visible: Boolean) = controller.setToolWindowVisible(visible)

    private fun chooseAsset() {
        val choices = arrayOf("单张 PNG/GIF", "PNG 帧序列", "PNG 精灵图")
        when (javax.swing.JOptionPane.showOptionDialog(
            this,
            "选择素材导入方式",
            "导入像素动画",
            javax.swing.JOptionPane.DEFAULT_OPTION,
            javax.swing.JOptionPane.PLAIN_MESSAGE,
            null,
            choices,
            choices[0]
        )) {
            0 -> chooseSingleAsset()
            1 -> choosePngSequence()
            2 -> chooseSpriteSheet()
        }
    }

    private fun chooseSingleAsset() {
        val descriptor = FileChooserDescriptor(true, false, false, false, false, false).apply {
            title = "选择单张 PNG 或 GIF"
            description = "支持 PNG 或动画 GIF"
            withFileFilter { it.extension?.lowercase() in setOf("png", "gif") }
        }
        FileChooser.chooseFile(descriptor, project, null)?.let { file ->
            loadAsset(Path.of(file.path), restoring = false)
        }
    }

    private fun choosePngSequence() {
        val descriptor = FileChooserDescriptor(true, false, false, false, false, true).apply {
            title = "选择 PNG 动画帧"
            description = "可多选 2–${AssetLoader.MAX_FRAMES} 张 PNG，将按文件名自然排序"
            withFileFilter { it.extension?.lowercase() == "png" }
        }
        val paths = FileChooser.chooseFiles(descriptor, project, null).map { Path.of(it.path) }
        if (paths.isNotEmpty()) loadPngSequence(paths, restoring = false)
    }

    private fun chooseSpriteSheet() {
        val descriptor = FileChooserDescriptor(true, false, false, false, false, false).apply {
            title = "选择 PNG 精灵图"
            description = "选择由等尺寸动画帧组成的 PNG 图片"
            withFileFilter { it.extension?.lowercase() == "png" }
        }
        val file = FileChooser.chooseFile(descriptor, project, null) ?: return
        val path = Path.of(file.path)
        val columns = JSpinner(SpinnerNumberModel(4, 1, AssetLoader.MAX_FRAMES, 1))
        val rows = JSpinner(SpinnerNumberModel(1, 1, AssetLoader.MAX_FRAMES, 1))
        val delay = JSpinner(SpinnerNumberModel(100, 20, 10_000, 10))
        val form = JPanel(GridLayout(3, 2, 8, 8)).apply {
            add(JLabel("列数")); add(columns)
            add(JLabel("行数")); add(rows)
            add(JLabel("单帧时长（毫秒）")); add(delay)
        }
        val result = javax.swing.JOptionPane.showConfirmDialog(
            this,
            form,
            "设置精灵图网格",
            javax.swing.JOptionPane.OK_CANCEL_OPTION,
            javax.swing.JOptionPane.PLAIN_MESSAGE
        )
        if (result == javax.swing.JOptionPane.OK_OPTION) {
            loadSpriteSheet(path, columns.value as Int, rows.value as Int, delay.value as Int, restoring = false)
        }
    }

    private fun restoreSavedAsset() {
        runCatching {
            when (settings.selectedAssetMode) {
                PixelBuddySettings.ASSET_MODE_SEQUENCE -> {
                    val paths = settings.selectedAssetPaths.map { Path.of(it) }
                    if (paths.size < 2) controller.clearInvalidAsset() else loadPngSequence(paths, restoring = true)
                }
                PixelBuddySettings.ASSET_MODE_SPRITE_SHEET -> {
                    val path = settings.selectedAssetPath?.let(Path::of)
                    if (path == null) controller.clearInvalidAsset()
                    else loadSpriteSheet(
                        path,
                        settings.spriteSheetColumns,
                        settings.spriteSheetRows,
                        settings.spriteSheetFrameDelayMillis,
                        restoring = true
                    )
                }
                else -> settings.selectedAssetPath?.let { loadAsset(Path.of(it), restoring = true) }
            }
        }.onFailure { controller.clearInvalidAsset() }
    }

    private fun loadAsset(assetPath: Path, restoring: Boolean) {
        loadInBackground("加载像素伙伴图片", restoring, { AssetLoader.load(assetPath) }) { loaded ->
            if (restoring) controller.restoreAsset(loaded) else controller.setAsset(loaded, assetPath)
        }
    }

    private fun loadPngSequence(paths: List<Path>, restoring: Boolean) {
        loadInBackground("加载 PNG 帧序列", restoring, { AssetLoader.loadPngSequence(paths) }) { loaded ->
            if (restoring) controller.restoreImportedAnimation(loaded) else controller.setPngSequence(loaded, paths)
        }
    }

    private fun loadSpriteSheet(path: Path, columns: Int, rows: Int, delayMillis: Int, restoring: Boolean) {
        loadInBackground("切分 PNG 精灵图", restoring, { AssetLoader.loadSpriteSheet(path, columns, rows, delayMillis) }) { loaded ->
            if (restoring) controller.restoreImportedAnimation(loaded)
            else controller.setSpriteSheet(loaded, path, columns, rows, delayMillis)
        }
    }

    private fun loadInBackground(
        title: String,
        restoring: Boolean,
        load: () -> AnimationClip,
        onLoaded: (AnimationClip) -> Unit
    ) {
        object : Task.Backgroundable(project, title, false) {
                override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                    val result = runCatching(load)
                    ApplicationManager.getApplication().invokeLater {
                        if (disposed.get()) return@invokeLater
                        result.onSuccess {
                            onLoaded(it)
                        }.onFailure {
                            if (restoring) controller.clearInvalidAsset()
                            else status.text = "图片读取失败，继续使用当前动画：${it.message ?: "格式不受支持"}"
                        }
                    }
                }
        }.queue()
    }

    private fun showSettingsDialog() {
        val speedSlider = JSlider(25, 300, (settings.speedMultiplier * 100).toInt()).apply {
            majorTickSpacing = 100
            paintTicks = true
            paintLabels = true
            addChangeListener { controller.setSpeed(value / 100.0) }
        }

        var selectedRgb = settings.backgroundArgb and 0x00FFFFFF
        val opacitySlider = JSlider(0, 100, Color(settings.backgroundArgb, true).alpha * 100 / 255)
        val colorButton = JButton()

        fun applyBackground() {
            val alpha = (opacitySlider.value * 255 + 50) / 100
            val argb = (alpha shl 24) or selectedRgb
            controller.setBackgroundArgb(argb)
            colorButton.text = "#%06X".format(selectedRgb)
            colorButton.background = Color(selectedRgb)
            colorButton.isOpaque = true
        }

        colorButton.addActionListener {
            val chosen = javax.swing.JColorChooser.showDialog(
                this,
                "选择背景颜色",
                Color(selectedRgb)
            )
            if (chosen != null) {
                selectedRgb = chosen.rgb and 0x00FFFFFF
                applyBackground()
            }
        }

        opacitySlider.addChangeListener { applyBackground() }

        val resetButton = JButton("恢复背景默认值").apply {
            addActionListener {
                selectedRgb = PixelBuddySettings.DEFAULT_BACKGROUND_ARGB and 0x00FFFFFF
                opacitySlider.value = 100
                applyBackground()
            }
        }
        applyBackground()

        val content = JPanel().apply {
            layout = javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS)
            add(JPanel(FlowLayout(FlowLayout.LEFT)).apply {
                add(JLabel("动画速度"))
                add(speedSlider)
            })
            add(JPanel(FlowLayout(FlowLayout.LEFT)).apply {
                add(JLabel("背景颜色"))
                add(colorButton)
            })
            add(JPanel(FlowLayout(FlowLayout.LEFT)).apply {
                add(JLabel("背景透明度"))
                add(opacitySlider)
                add(JLabel("%"))
            })
            add(JPanel(FlowLayout(FlowLayout.RIGHT)).apply { add(resetButton) })
        }
        javax.swing.JOptionPane.showMessageDialog(this, content, "Pixel Buddy 设置", javax.swing.JOptionPane.PLAIN_MESSAGE)
    }
}
