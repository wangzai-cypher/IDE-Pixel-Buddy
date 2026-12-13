package com.idepixel.common.animation

import java.awt.AlphaComposite
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import javax.imageio.metadata.IIOMetadata
import javax.imageio.stream.ImageInputStream
import org.w3c.dom.Node

object AssetLoader {
    const val MAX_FILE_BYTES = 20L * 1024 * 1024
    const val MAX_FRAMES = 240
    const val MAX_DIMENSION = 1024

    fun load(path: Path): AnimationClip {
        if (!Files.isRegularFile(path)) throw AssetLoadException("所选图片不存在或不可访问")
        if (Files.size(path) > MAX_FILE_BYTES) throw AssetLoadException("图片文件过大（上限 20 MB）")
        val suffix = path.fileName.toString().substringAfterLast('.', "").lowercase()
        if (suffix !in setOf("png", "gif")) throw AssetLoadException("仅支持 PNG 或 GIF 图片")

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

    private fun readGif(reader: javax.imageio.ImageReader, count: Int): List<AnimationFrame> {
        val logical = reader.streamMetadata?.let(::logicalScreenSize)
        val canvasWidth = logical?.first ?: reader.getWidth(0)
        val canvasHeight = logical?.second ?: reader.getHeight(0)
        ensureDimensions(canvasWidth, canvasHeight)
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
