# IDE Pixel Buddy

IntelliJ IDEA 中的像素动画伙伴插件。工程由三个 Gradle 子模块组成：

- `IDE-Pixel-Common`：与 IDE 解耦的动画帧模型和内置动画。
- `IDE-Pixel-Assets`：PNG/GIF 解码、PNG 帧序列排序和精灵图切片；依赖 Common。
- `IDE-Pixel-Plugin`：IDEA 插件注册、素材导入界面、ToolWindow、动画控制和用户设置。

## 环境与构建

- IntelliJ IDEA 2026.3 平台，最低兼容 build 263。
- Java 17 及以上；Gradle Wrapper 9.2.1。
- Kotlin 2.4.0、IntelliJ Platform Gradle Plugin 2.20.1。

在 Windows PowerShell 运行：

```powershell
.\gradlew.bat :IDE-Pixel-Plugin:buildPlugin
```

运行隔离的 IntelliJ 沙箱实例：

```powershell
.\gradlew.bat :IDE-Pixel-Plugin:runIde
```

插件包位于 `IDE-Pixel-Plugin/build/distributions/`。在沙箱 IDE 的右侧打开 **Pixel Buddy** 工具窗口。

## 当前功能

- 播放/暂停和切换内置动画。
- 导入单张 PNG/GIF、多张 PNG 帧序列（按文件名自然排序）或指定行列的 PNG 精灵图。
- PNG 帧序列和精灵图配置会保存在 IDE 设置中并在重启后恢复。
- 在设置对话框调整动画速度、画布背景颜色和透明度；设置保存在 IDE 配置中。
- 背景颜色和透明度可恢复默认值；画布尺寸保持默认。
- 素材大小限制 20 MB，最大尺寸 1024×1024，最多 240 帧。

若保存的素材路径不可用，插件继续显示内置动画。更丰富的素材/动作编辑和 IDE 编译状态联动属于后续阶段。
