# Animation Asset Import Implementation Plan

> **For agentic workers:** Use this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Support persistent PNG frame-sequence and sprite-sheet animations in Pixel Buddy.

**Architecture:** Move image decoding into a new platform-independent `IDE-Pixel-Assets` module that depends on the animation model in Common. The plugin owns import dialogs and persisted source selection, then delegates decoding to Assets.

**Tech Stack:** Kotlin, Gradle multi-project, JDK ImageIO, Swing, IntelliJ Platform FileChooser.

**Spec:** `docs/superpowers/specs/2026-12-13-animation-asset-import-design.md`

## Global Constraints

- Keep Common independent of IntelliJ Platform APIs and decoding implementation.
- Keep all new implementation in Kotlin; use Java/JVM APIs only through Kotlin interop.
- Preserve existing 20 MB per file, 1024×1024, and 240-frame limits; cap a PNG sequence at 20 MB total and 32 million decoded pixels.
- Preserve single PNG/GIF loading and built-in fallback behavior.

## Review Focus

- Numeric filename ordering such as `frame1`, `frame2`, `frame10` remains natural.
- Mismatched sequence dimensions and non-divisible sprite grids fail without replacing the active animation.
- Corrupt or missing saved source files fall back safely to built-in animation.
- Old settings without the new import fields continue restoring the single selected asset.
- Grid products above 240 and frame delays outside the supported model range are rejected or normalized.

---

### Task 1: Split asset decoding into its own module

**Files:**
- Modify: `settings.gradle.kts`
- Create: `IDE-Pixel-Assets/build.gradle.kts`
- Modify: `IDE-Pixel-Plugin/build.gradle.kts`
- Move: `IDE-Pixel-Common/src/main/kotlin/com/idepixel/common/animation/AssetLoader.kt` to `IDE-Pixel-Assets/src/main/kotlin/com/idepixel/assets/AssetLoader.kt`
- Modify: `IDE-Pixel-Common/src/main/kotlin/com/idepixel/common/animation/AnimationClip.kt`
- Modify: `IDE-Pixel-Assets/src/main/kotlin/com/idepixel/assets/AssetLoader.kt`
- Modify: plugin imports that use `AssetLoader` or `AssetLoadException`

**Interfaces:**
- `IDE-Pixel-Assets` depends on `IDE-Pixel-Common`.
- `AssetLoader.load(path: Path): AnimationClip`
- `AssetLoader.loadPngSequence(paths: List<Path>): AnimationClip`
- `AssetLoader.loadSpriteSheet(path: Path, columns: Int, rows: Int, frameDelayMillis: Int): AnimationClip`

- [x] Register the Assets module and establish the Common → Assets → Plugin dependency boundaries.
- [x] Move existing PNG/GIF decoding into Assets without changing single-file behavior.
- [x] Add natural filename sorting and validation for multi-PNG sequences.
- [x] Add bounded, row-major PNG sprite-sheet slicing with frame delay validation.

### Task 2: Persist import mode and add import UI

**Files:**
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/settings/PixelBuddySettings.kt`
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyController.kt`
- Modify: `IDE-Pixel-Plugin/src/main/kotlin/com/idepixel/plugin/ui/PixelBuddyPanel.kt`
- Modify: `README.md`

**Interfaces:**
- Persist asset mode, selected sequence paths, and sprite-sheet path/grid/delay values.
- Controller entry points distinguish single-file, sequence, and sprite-sheet selections while restoring the corresponding clip.
- Panel presents the import-mode choice and delegates decoding to the Assets module on a background task.

- [x] Preserve single PNG/GIF selection and add multi-file PNG sequence selection.
- [x] Add PNG sprite-sheet selection and a rows/columns/base-delay dialog.
- [x] Restore each import mode from persisted paths and fall back safely when a saved source is missing.
- [x] Update README module map and asset import instructions.
- [x] Run `./gradlew :IDE-Pixel-Plugin:compileKotlin` and `./gradlew :IDE-Pixel-Plugin:buildPlugin`; do not invoke test tasks.
