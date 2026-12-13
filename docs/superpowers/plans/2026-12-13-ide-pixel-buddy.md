# IDE Pixel Buddy Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver an installable IntelliJ IDEA MVP plugin with an animated pixel buddy ToolWindow, basic local image selection, and persistent playback settings.

**Architecture:** Convert the Maven root into a Kotlin Gradle multi-project build. Keep `IDE-Pixel-Common` as a platform-independent library for animation frames and asset decoding; add `IDE-Pixel-Plugin` for IntelliJ registration, ToolWindow UI, file selection, and persistent settings. The plugin module depends on common, while common has no IntelliJ dependencies.

**Tech Stack:** Kotlin 2.4.0, Gradle 9.2.1 Kotlin DSL, JetBrains IntelliJ Platform Gradle Plugin 2.20.1, Swing, JDK ImageIO, IntelliJ Platform APIs.

**Spec:** `docs/superpowers/specs/2026-12-13-ide-pixel-buddy-design.md`

## Global Constraints

- Register a ToolWindow named Pixel Buddy and let IDEA manage docking.
- Keep animation rendering and Swing Timer callbacks on the Swing UI thread; stop timers when the ToolWindow content is disposed.
- Persist playback state, animation speed, and selected asset path; do not persist decoded frames.
- Use default background and canvas size in the MVP.
- Support common PNG and animated GIF resources, report invalid files, and fall back to built-in animation when a saved path is unavailable.
- Keep the common module free of IntelliJ platform dependencies.

## Review Focus

- Missing or corrupt external image path: verify fallback to the built-in animation and a comprehensible user message.
- Very large or malformed image: verify decoding rejects it safely without freezing the UI or exhausting memory.
- GIF with varying frame delays or disposal: verify playback does not produce invalid frame order or stale pixels.
- ToolWindow hide/disposal and recreation: verify timer is stopped and restarted without duplicate animation loops.
- Persisted settings from an earlier or invalid state: verify safe defaults and valid playback speed bounds.

---

### Task 1: Establish Kotlin Gradle multi-module build

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `IDE-Pixel-Common/build.gradle.kts`
- Create: `IDE-Pixel-Plugin/build.gradle.kts`
- Create: `gradlew`, `gradlew.bat`, `gradle/wrapper/*`
- Modify: `pom.xml` (remove obsolete Maven build after Gradle build is operational)
- Modify: `IDE-Pixel-Common/pom.xml` (remove obsolete Maven descriptor after Gradle build is operational)

**Interfaces:**
- Produces Gradle projects `:IDE-Pixel-Common` and `:IDE-Pixel-Plugin`.
- `:IDE-Pixel-Plugin` applies the JetBrains IntelliJ Platform plugin and depends on `:IDE-Pixel-Common`.
- `:IDE-Pixel-Common` is Kotlin/JVM only.

- [ ] Select a currently supported IntelliJ Platform Gradle Plugin and IDEA SDK baseline, documenting compatible JDK/IDE versions in README.
- [ ] Configure the Gradle wrapper and both modules with Kotlin compilation.
- [ ] Run `gradlew tasks` and `gradlew :IDE-Pixel-Common:assemble`; confirm Gradle recognizes both modules and common compiles.

### Task 2: Implement common animation and asset model

**Files:**
- Create: `IDE-Pixel-Common/src/main/kotlin/com/idepixel/common/animation/AnimationClip.kt`
- Create: `IDE-Pixel-Common/src/main/kotlin/com/idepixel/common/animation/AssetLoader.kt`
- Create: `IDE-Pixel-Common/src/main/kotlin/com/idepixel/common/animation/BuiltInAnimations.kt`
- Create: `IDE-Pixel-Common/src/main/resources/animations/*`

**Interfaces:**
- `data class AnimationFrame(val image: BufferedImage, val delayMillis: Int)`
- `data class AnimationClip(val name: String, val frames: List<AnimationFrame>)`
- `object AssetLoader { fun load(path: Path): AnimationClip }`
- `object BuiltInAnimations { fun all(): List<AnimationClip> }`

- [ ] Define immutable clip/frame types and validate non-empty frames and bounded positive delay values.
- [ ] Load PNG as one frame and animated GIF frames with per-frame delay and disposal handling through JDK ImageIO.
- [ ] Enforce documented limits for file size, frame count, and decoded dimensions; throw a typed `AssetLoadException` with a user-safe message.
- [ ] Add a small original pixel character animation as bundled resources and expose it through `BuiltInAnimations.all()`.
- [ ] Compile `:IDE-Pixel-Common:assemble` and inspect the packaged resources.

### Task 3: Register plugin and persistent settings

**Files:**
- Create: `IDE-Pixel-Plugin/src/main/resources/META-INF/plugin.xml`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/settings/PixelBuddySettings.kt`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/settings/PixelBuddySettingsService.kt`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/PixelBuddyProjectService.kt`

**Interfaces:**
- `data class PixelBuddySettingsState(var selectedAssetPath: String?, var speedMultiplier: Double, var isPlaying: Boolean)`
- `class PixelBuddySettingsService : PersistentStateComponent<PixelBuddySettingsState>`
- The project service owns project-scoped runtime selection and exposes settings to the ToolWindow.

- [ ] Register plugin metadata, compatible platform range, project service, and right-anchored ToolWindow factory.
- [ ] Implement persistent state with safe defaults and clamp `speedMultiplier` to a documented range.
- [ ] Confirm plugin module resolves common classes and `verifyPlugin` succeeds.

### Task 4: Build ToolWindow UI and animation lifecycle

**Files:**
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyToolWindowFactory.kt`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyPanel.kt`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelCanvas.kt`
- Create: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyController.kt`

**Interfaces:**
- `PixelBuddyPanel(settings: PixelBuddySettingsService, controller: PixelBuddyController): JPanel`
- `PixelCanvas.setFrame(frame: AnimationFrame)` and `PixelCanvas.setBackgroundColor(color: Color)`.
- `PixelBuddyController.play()`, `pause()`, `nextAnimation()`, `selectAsset(path: Path)`, and `setSpeed(multiplier: Double)`.

- [ ] Render the current frame with aspect-preserving nearest-neighbor scaling on a custom Swing component.
- [ ] Add toolbar actions for play/pause, next built-in animation, choose local image, and settings.
- [ ] Drive frames with a Swing Timer on the EDT; stop it when ToolWindow content is disposed and avoid duplicate timers on recreation.
- [ ] Show readable status/error feedback and retain built-in animation if selected asset loading fails.
- [ ] Implement settings popup for animation speed; background and canvas size remain defaults.
- [ ] Run `gradlew :IDE-Pixel-Plugin:buildPlugin` and `gradlew :IDE-Pixel-Plugin:runIde`; confirm ToolWindow appears and controls work.

### Task 5: Document build, install, and feature boundaries

**Files:**
- Create: `README.md`

**Interfaces:**
- README documents supported IDEA/JDK baseline, build command, sandbox run command, packaged plugin location, installation steps, supported asset behavior, and deferred roadmap.

- [ ] Document the module responsibilities and supported PNG/GIF input limits.
- [ ] Build the distributable plugin and ensure README commands match the verified Gradle tasks.
