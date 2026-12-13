package com.idepixel.plugin.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.idepixel.common.animation.AssetLoader
import com.idepixel.plugin.settings.PixelBuddySettings
import com.idepixel.plugin.settings.PixelBuddySettingsService
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import java.nio.file.Path
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JSlider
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
        toolbar.add(JButton("选择图片").apply { addActionListener { chooseAsset() } })
        toolbar.add(JButton("设置").apply { addActionListener { showSettingsDialog() } })
        add(toolbar, BorderLayout.NORTH)
        add(canvas, BorderLayout.CENTER)
        add(status, BorderLayout.SOUTH)
        settings.selectedAssetPath?.let { loadAsset(Path.of(it), restoring = true) }
    }

    override fun dispose() {
        disposed.set(true)
        controller.dispose()
    }

    fun setToolWindowVisible(visible: Boolean) = controller.setToolWindowVisible(visible)

    private fun chooseAsset() {
        val descriptor = FileChooserDescriptor(true, false, false, false, false, false).apply {
            title = "选择像素伙伴图片"
            description = "支持 PNG 或 GIF"
            withFileFilter { it.extension?.lowercase() in setOf("png", "gif") }
        }
        FileChooser.chooseFile(descriptor, project, null)?.let { file ->
            loadAsset(Path.of(file.path), restoring = false)
        }
    }

    private fun loadAsset(assetPath: Path, restoring: Boolean) {
        object : Task.Backgroundable(project, "加载像素伙伴图片", false) {
                override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                    val result = runCatching { AssetLoader.load(assetPath) }
                    ApplicationManager.getApplication().invokeLater {
                        if (disposed.get()) return@invokeLater
                        result.onSuccess {
                            if (restoring) controller.restoreAsset(it, assetPath) else controller.setAsset(it, assetPath)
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
