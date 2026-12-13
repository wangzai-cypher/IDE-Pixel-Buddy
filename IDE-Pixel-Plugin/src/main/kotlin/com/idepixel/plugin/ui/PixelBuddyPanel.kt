package com.idepixel.plugin.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.idepixel.common.animation.AssetLoader
import com.idepixel.plugin.settings.PixelBuddySettingsService
import java.awt.BorderLayout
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
        toolbar.add(JButton("速度").apply { addActionListener { showSpeedPopup() } })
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

    private fun showSpeedPopup() {
        val slider = JSlider(25, 300, (settings.speedMultiplier * 100).toInt()).apply {
            majorTickSpacing = 100
            paintTicks = true
            paintLabels = true
            addChangeListener { controller.setSpeed(value / 100.0) }
        }
        javax.swing.JOptionPane.showMessageDialog(this, slider, "动画速度", javax.swing.JOptionPane.PLAIN_MESSAGE)
    }
}
