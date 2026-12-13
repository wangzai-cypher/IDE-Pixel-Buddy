# Pixel Buddy Background Customization Implementation Plan

> **For agentic workers:** Use this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Add persistent canvas background color and opacity controls to the Pixel Buddy settings dialog.

**Architecture:** Store the background ARGB value in the existing application-level settings component. Keep the canvas responsible for rendering a translucent background over the ToolWindow parent, and let the panel dialog update settings and canvas together.

**Tech Stack:** Kotlin, Swing, IntelliJ Platform PersistentStateComponent.

**Spec:** `docs/superpowers/specs/2026-12-13-background-customization-design.md`

## Global Constraints

- Default background remains `#1F2636` at 100% opacity.
- Opacity is clamped to 0–100%, including values loaded from older or malformed settings.
- Existing speed, playback, animation switching, and asset selection behavior remains available.
- Do not add background image or canvas size settings.

## Review Focus

- Existing persisted configuration without the new property uses the default ARGB value.
- 0% and 100% opacity render as fully transparent and opaque backgrounds respectively.
- Reset updates both the visible canvas and persisted values.

---

### Task 1: Persist and render the background setting

**Files:**
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/settings/PixelBuddySettings.kt`
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelCanvas.kt`
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyController.kt`

**Interfaces:**
- `PixelBuddySettings.backgroundArgb: Int`, defaulting to opaque `#1F2636`.
- `PixelCanvas.setBackgroundArgb(argb: Int)` updates the painted background.
- Controller applies persisted ARGB on initialization and persists changes from the panel.

- [x] Add a default ARGB setting and normalize its alpha channel to the supported 0–100% opacity representation.
- [x] Render the configured translucent color over the ToolWindow parent while preserving nearest-neighbor character rendering.
- [x] Apply and persist the initial and updated background ARGB values through the controller.

### Task 2: Add background controls to settings dialog

**Files:**
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyPanel.kt`
- Modify: `README.md`

**Interfaces:**
- Replace the direct speed popup entry with a settings dialog containing speed, background color, opacity, and reset-to-default controls.
- Color and opacity changes immediately update the canvas and persistent settings.

- [x] Add the color chooser, 0–100% opacity slider, and reset action while retaining the speed slider.
- [x] Use the dialog to document the new persistent background customization in the README.
- [x] Run `./gradlew :IDE-Pixel-Plugin:compileKotlin` and `./gradlew :IDE-Pixel-Plugin:buildPlugin`; confirm both finish successfully without invoking test tasks.
