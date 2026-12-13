package com.idepixel.assets

import com.idepixel.common.animation.AnimationClip
import com.idepixel.common.animation.AnimationFrame

import java.awt.AlphaComposite
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.metadata.IIOMetadata
import javax.imageio.stream.ImageInputStream
import org.w3c.dom.Node

object AssetLoader {
    const val MAX_FILE_BYTES = 20L * 1024 * 1024
    const val MAX_FRAMES = 240
    const val MAX_DIMENSION = 1024
    const val MAX_SEQUENCE_BYTES = MAX_FILE_BYTES
    private const val MAX_DECODED_PIXELS = 32L * 1024 * 1024

    fun load(path: Path): AnimationClip {
        val suffix = validateSource(path, setOf("png", "gif"))

        try {
            ImageIO.createImageInputStream(path.toFile()).use { input ->
                val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
                    ?: throw AssetLoadException("无法识别图片格式")
                reader.input = input
                try {
                    val count = runCatching { reader.getNumImages(true) }.getOrDefault(1).coerceAtLeast(1)
                    if (count > MAX_FRAMES) throw AssetLoadException("动画帧数超过上限（$MAX_FRAMES 帧）")
                    val frames = if (suffix == "gif") readGif(reader, count) else {
                        ensureDimensions(reader.getWidth(0), reader.getHeight(0))
                        listOf(AnimationFrame(reader.read(0), 500))
                    }
                    return AnimationClip(path.fileName.toString(), frames)
                } finally {
                    reader.dispose()
                }
            }
        } catch (e: AssetLoadException) {
            throw e
        } catch (e: Exception) {
            throw AssetLoadException("图片读取失败，请确认文件未损坏", e)
        }
    }

    fun loadPngSequence(paths: List<Path>): AnimationClip {
        if (paths.size !in 2..MAX_FRAMES) throw AssetLoadException("PNG 帧序列需要 2–$MAX_FRAMES 张图片")
        val sortedPaths = paths.sortedWith { left, right -> compareNaturally(left.fileName.toString(), right.fileName.toString()) }
        val frames = ArrayList<AnimationFrame>(sortedPaths.size)
        var totalBytes = 0L
        var totalPixels = 0L
        var frameSize: Pair<Int, Int>? = null
        for (path in sortedPaths) {
            validateSource(path, setOf("png"))
            totalBytes += Files.size(path)
            if (totalBytes > MAX_SEQUENCE_BYTES) throw AssetLoadException("PNG 帧序列总大小不能超过 20 MB")
            val frame = readPng(path, MAX_DECODED_PIXELS - totalPixels)
            val dimensions = frame.image.width to frame.image.height
            if (frameSize != null && frameSize != dimensions) throw AssetLoadException("帧序列中的 PNG 尺寸必须一致")
            frameSize = dimensions
            totalPixels += frame.image.width.toLong() * frame.image.height
            if (totalPixels > MAX_DECODED_PIXELS) throw AssetLoadException("PNG 帧序列解码后总像素过多")
            frames += frame
        }
        return AnimationClip("PNG 帧序列（${frames.size} 帧）", frames)
    }

    fun loadSpriteSheet(path: Path, columns: Int, rows: Int, frameDelayMillis: Int): AnimationClip {
        validateSource(path, setOf("png"))
        if (columns < 1 || rows < 1 || columns.toLong() * rows > MAX_FRAMES) {
            throw AssetLoadException("精灵图行列数无效，最多支持 $MAX_FRAMES 帧")
        }
        if (frameDelayMillis !in AnimationFrame.MIN_FRAME_DELAY_MILLIS..AnimationFrame.MAX_FRAME_DELAY_MILLIS) {
            throw AssetLoadException("单帧时长需在 ${AnimationFrame.MIN_FRAME_DELAY_MILLIS}–${AnimationFrame.MAX_FRAME_DELAY_MILLIS} 毫秒之间")
        }
        val sheet = readPng(path).image
        if (sheet.width % columns != 0 || sheet.height % rows != 0) {
            throw AssetLoadException("精灵图宽高必须能被列数和行数整除")
        }
        val frameWidth = sheet.width / columns
        val frameHeight = sheet.height / rows
        val frames = buildList(rows * columns) {
            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    add(AnimationFrame(copy(sheet.getSubimage(column * frameWidth, row * frameHeight, frameWidth, frameHeight)), frameDelayMillis))
                }
            }
        }
        return AnimationClip("PNG 精灵图（${frames.size} 帧）", frames)
    }

    private fun readPng(path: Path, maxPixels: Long = MAX_DECODED_PIXELS): AnimationFrame {
        validateSource(path, setOf("png"))
        val image = try {
            ImageIO.createImageInputStream(path.toFile()).use { input ->
                val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
                    ?: throw AssetLoadException("无法识别 PNG 图片")
                reader.input = input
                try {
                    if (!reader.formatName.equals("png", ignoreCase = true)) throw AssetLoadException("所选文件内容不是 PNG 图片")
                    val width = reader.getWidth(0)
                    val height = reader.getHeight(0)
                    ensureDimensions(width, height)
                    if (width.toLong() * height > maxPixels) throw AssetLoadException("PNG 帧序列解码后总像素过多")
                    reader.read(0) ?: throw AssetLoadException("无法读取 PNG 图片")
                } finally {
                    reader.dispose()
                }
            }
        } catch (e: AssetLoadException) {
            throw e
        } catch (e: Exception) {
            throw AssetLoadException("PNG 图片读取失败，请确认文件未损坏", e)
        }
        return AnimationFrame(image, 100)
    }

    private fun validateSource(path: Path, extensions: Set<String>): String {
        if (!Files.isRegularFile(path)) throw AssetLoadException("所选图片不存在或不可访问")
        if (Files.size(path) > MAX_FILE_BYTES) throw AssetLoadException("图片文件过大（上限 20 MB）")
        val suffix = path.fileName.toString().substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (suffix !in extensions) throw AssetLoadException("仅支持 ${extensions.joinToString("/", transform = String::uppercase)} 图片")
        return suffix
    }

    private fun compareNaturally(left: String, right: String): Int {
        val leftParts = Regex("\\d+|\\D+").findAll(left.lowercase(Locale.ROOT)).map { it.value }.toList()
        val rightParts = Regex("\\d+|\\D+").findAll(right.lowercase(Locale.ROOT)).map { it.value }.toList()
        for (index in 0 until minOf(leftParts.size, rightParts.size)) {
            val a = leftParts[index]
            val b = rightParts[index]
            val comparison = if (a.first().isDigit() && b.first().isDigit()) {
                val normalizedA = a.trimStart('0').ifEmpty { "0" }
                val normalizedB = b.trimStart('0').ifEmpty { "0" }
                normalizedA.length.compareTo(normalizedB.length).takeIf { it != 0 } ?: normalizedA.compareTo(normalizedB)
            } else {
                a.compareTo(b)
            }
            if (comparison != 0) return comparison
        }
        return leftParts.size.compareTo(rightParts.size).takeIf { it != 0 } ?: left.compareTo(right, ignoreCase = true)
    }

    private fun readGif(reader: javax.imageio.ImageReader, count: Int): List<AnimationFrame> {
        val logical = reader.streamMetadata?.let(::logicalScreenSize)
        val canvasWidth = logical?.first ?: reader.getWidth(0)
        val canvasHeight = logical?.second ?: reader.getHeight(0)
        ensureDimensions(canvasWidth, canvasHeight)
        if (canvasWidth.toLong() * canvasHeight * count > MAX_DECODED_PIXELS) {
            throw AssetLoadException("GIF 动画解码后总像素过多")
        }
        val canvas = BufferedImage(canvasWidth, canvasHeight, BufferedImage.TYPE_INT_ARGB)
        val output = ArrayList<AnimationFrame>(count)
        var restore: BufferedImage? = null
        var previousBounds: Rectangle? = null
        var previousDisposal: String? = null

        repeat(count) { index ->
            ensureDimensions(reader.getWidth(index), reader.getHeight(index))
            if (previousDisposal == "restoreToBackgroundColor") {
                previousBounds?.let { bounds ->
                    val graphics = canvas.createGraphics()
                    graphics.composite = AlphaComposite.Clear
                    graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height)
                    graphics.dispose()
                }
            } else if (previousDisposal == "restoreToPrevious" && restore != null) {
                val graphics = canvas.createGraphics()
                graphics.composite = AlphaComposite.Src
                graphics.drawImage(restore, 0, 0, null)
                graphics.dispose()
            }

            val image = reader.read(index)
            val meta = reader.getImageMetadata(index)
            val descriptor = findNode(meta, "ImageDescriptor")
            val x = descriptor?.int("imageLeftPosition") ?: 0
            val y = descriptor?.int("imageTopPosition") ?: 0
            val disposal = findNode(meta, "GraphicControlExtension")?.attribute("disposalMethod") ?: "none"
            if (disposal == "restoreToPrevious") restore = copy(canvas)
            val graphics = canvas.createGraphics()
            graphics.drawImage(image, x, y, null)
            graphics.dispose()

            output += AnimationFrame(copy(canvas), gifDelayMillis(meta))
            previousBounds = Rectangle(x, y, image.width, image.height)
            previousDisposal = disposal
        }
        return output
    }

    private fun ensureDimensions(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw AssetLoadException("图片尺寸超出限制（最大 ${MAX_DIMENSION}×$MAX_DIMENSION）")
        }
    }

    private fun logicalScreenSize(metadata: IIOMetadata): Pair<Int, Int>? {
        val node = findNode(metadata, "LogicalScreenDescriptor") ?: return null
        return (node.int("logicalScreenWidth") ?: return null) to
            (node.int("logicalScreenHeight") ?: return null)
    }

    private fun gifDelayMillis(metadata: IIOMetadata): Int {
        val hundredths = (findNode(metadata, "GraphicControlExtension")?.int("delayTime") ?: 10).coerceIn(2, 1000)
        return (hundredths.toLong() * 10L).toInt()
    }

    private fun findNode(metadata: IIOMetadata, name: String): Node? =
        runCatching { findNode(metadata.getAsTree(metadata.nativeMetadataFormatName), name) }.getOrNull()

    private fun findNode(parent: Node, name: String): Node? {
        if (parent.nodeName == name) return parent
        for (i in 0 until parent.childNodes.length) findNode(parent.childNodes.item(i), name)?.let { return it }
        return null
    }

    private fun Node.attribute(name: String): String? = attributes?.getNamedItem(name)?.nodeValue
    private fun Node.int(name: String): Int? = attribute(name)?.toIntOrNull()

    private fun copy(image: BufferedImage): BufferedImage = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB).also {
        val graphics = it.createGraphics()
        graphics.drawImage(image, 0, 0, null)
        graphics.dispose()
    }
}

class AssetLoadException(message: String, cause: Throwable? = null) : Exception(message, cause)
