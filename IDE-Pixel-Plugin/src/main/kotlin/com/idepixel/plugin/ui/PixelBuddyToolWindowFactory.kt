package com.idepixel.plugin.ui

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.ex.ToolWindowManagerListener
import com.intellij.ui.content.ContentFactory

class PixelBuddyToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = PixelBuddyPanel(project)
        val content = ContentFactory.getInstance().createContent(panel, "", false)
        panel.setToolWindowVisible(toolWindow.isVisible)
        project.messageBus.connect(panel).subscribe(ToolWindowManagerListener.TOPIC, object : ToolWindowManagerListener {
            override fun stateChanged(toolWindowManager: ToolWindowManager) {
                panel.setToolWindowVisible(toolWindowManager.getToolWindow("Pixel Buddy")?.isVisible == true)
            }
        })
        content.setDisposer(panel)
        toolWindow.contentManager.addContent(content)
    }
}
