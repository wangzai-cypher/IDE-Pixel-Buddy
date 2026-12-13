# Animation Asset Import Design

## Goal

Allow users to import PNG frame sequences and PNG sprite sheets as animations, while keeping single PNG and GIF import working and restoring the selected animation after IDE restart.

## User Experience

- The existing asset button opens an import choice: single PNG/GIF, PNG frame sequence, or PNG sprite sheet.
- Frame-sequence selection accepts 2–240 PNG files. Frames are sorted naturally by filename (`frame1`, `frame2`, `frame10`) and must have matching dimensions. Each frame uses a 100 ms base delay, still affected by the existing speed setting.
- Sprite-sheet selection accepts one PNG and asks for columns, rows, and base frame delay (default 100 ms). Cells are sliced left-to-right, top-to-bottom. The grid must divide the image evenly and contain at most 240 cells.
- Invalid or unsupported input shows a readable status and leaves the current animation active.
- The chosen import mode and source paths/grid parameters are persisted and restored at startup.

## Module Boundaries

- `IDE-Pixel-Common`: animation frame/clip models and built-in animations; no IDE or asset-decoding dependencies.
- `IDE-Pixel-Assets`: PNG/GIF decoding, frame-sequence ordering, sprite-sheet slicing, and asset-specific errors; depends on Common.
- `IDE-Pixel-Plugin`: IDEA file chooser, import dialogs, persistence, and ToolWindow UI; depends on Common and Assets.

All new code remains Kotlin. JDK ImageIO and IntelliJ Platform APIs are consumed from Kotlin; no Java source module is introduced.

## Limits

- Preserve the existing 20 MB file limit, 1024×1024 source/frame dimension limit, and 240-frame maximum.
- Limit a PNG sequence to 20 MB total and 32 million decoded pixels across the clip to bound memory use.
- Do not add frame editing, reordering UI, online libraries, or multi-action management.

## Acceptance

- Single PNG and GIF behavior continues to work.
- Multi-PNG selection produces a naturally ordered clip and updates the canvas.
- Sprite-sheet grid settings produce the expected frame order and timing.
- Invalid counts, dimensions, file types, and unreadable files fail safely without replacing the current clip.
- Sequence and sprite-sheet configuration survives IDE restart; missing files fall back to the built-in animation.
- Gradle compile and plugin package tasks succeed.
