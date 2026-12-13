package com.idepixel.plugin.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(name = "PixelBuddySettings", storages = [Storage("pixel-buddy.xml")])
class PixelBuddySettingsService : PersistentStateComponent<PixelBuddySettings> {
    private var state = PixelBuddySettings()

    override fun getState(): PixelBuddySettings = state

    override fun loadState(state: PixelBuddySettings) {
        state.normalize()
        this.state = state
    }
}
