package app.grainy.film

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Develops a captured frame on the GPU with the same shader the viewfinder uses. */
object FilmProcessor {

    /** Film doesn't need 50 MP; a ~12 MP negative keeps the grain honest and the GPU happy. */
    private const val MAX_EDGE = 4000

    fun develop(source: Bitmap, look: FilmLook, seed: Float, dateStamp: String?, camera: CameraBody): Bitmap {
        var src = source.scaledToMax(MAX_EDGE)
        if (camera.square) src = src.centreSquare()
        val w = src.width
        val h = src.height

        val effect = FilmShader().effect(look, w.toFloat(), h.toFloat(), time = seed * 13f, seed = seed)
        val reader = ImageReader.newInstance(
            w, h, PixelFormat.RGBA_8888, 1,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
        )
        val node = RenderNode("film").apply {
            setPosition(0, 0, w, h)
            setRenderEffect(effect)
        }
        node.beginRecording().drawBitmap(src, 0f, 0f, null)
        node.endRecording()

        val renderer = HardwareRenderer()
        val developed: Bitmap
        try {
            renderer.setSurface(reader.surface)
            renderer.setContentRoot(node)
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
            val image = reader.acquireNextImage() ?: error("GPU produced no frame")
            developed = image.use {
                val buffer = it.hardwareBuffer ?: error("Frame has no hardware buffer")
                buffer.use { hb ->
                    Bitmap.wrapHardwareBuffer(hb, ColorSpace.get(ColorSpace.Named.SRGB))!!
                        .copy(Bitmap.Config.ARGB_8888, true)
                }
            }
        } finally {
            renderer.destroy()
            node.discardDisplayList()
            reader.close()
        }

        if (dateStamp != null) {
            val height = h * 0.032f
            DateStamp.draw(Canvas(developed), dateStamp, right = w * 0.94f, bottom = h * 0.955f, height = height)
        }
        return if (camera.instant) developed.inInstantFrame() else developed
    }

    /**
     * Two frames on one piece of film. Light adds up on a negative, so the
     * second frame is screened over the first rather than averaged.
     */
    fun doubleExpose(first: Bitmap, second: Bitmap): Bitmap {
        val out = first.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = android.graphics.BlendMode.SCREEN }
        val src = android.graphics.Rect(0, 0, second.width, second.height)
        // Fill the first frame with the second, cropping like the viewfinder does.
        val s = max(out.width.toFloat() / second.width, out.height.toFloat() / second.height)
        val w = second.width * s
        val h = second.height * s
        val dst = android.graphics.RectF((out.width - w) / 2f, (out.height - h) / 2f, (out.width + w) / 2f, (out.height + h) / 2f)
        canvas.drawBitmap(second, src, dst, paint)
        return out
    }

    /** Decodes a gallery photo upright (EXIF applied) and no bigger than [maxEdge]. */
    fun decode(context: Context, uri: Uri, maxEdge: Int): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val edge = max(info.size.width, info.size.height)
            if (edge > maxEdge) {
                val s = maxEdge.toFloat() / edge
                decoder.setTargetSize((info.size.width * s).roundToInt(), (info.size.height * s).roundToInt())
            }
        }
    }

    /** The day a photo was taken, from its EXIF, so imports get their real date stamped. */
    fun takenOn(context: Context, uri: Uri): LocalDate? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?.takeIf { it.length >= 10 }
                ?.let { LocalDate.parse(it.substring(0, 10), DateTimeFormatter.ofPattern("yyyy:MM:dd")) }
        }
    }.getOrNull()

    private fun Bitmap.centreSquare(): Bitmap {
        val side = min(width, height)
        if (width == height) return this
        return Bitmap.createBitmap(this, (width - side) / 2, (height - side) / 2, side, side)
    }

    /** Mounts the photo in a white instant-film border with the wide bottom edge. */
    private fun Bitmap.inInstantFrame(): Bitmap {
        val side = (width * InstantFrame.SIDE).roundToInt()
        val top = (width * InstantFrame.TOP).roundToInt()
        val bottom = (width * InstantFrame.BOTTOM).roundToInt()
        val out = Bitmap.createBitmap(width + side * 2, height + top + bottom, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paper = InstantFrame.Paper.toArgb()
        canvas.drawPaint(Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, out.height.toFloat(),
                paper, AndroidColor.rgb(232, 227, 216), Shader.TileMode.CLAMP,
            )
        })
        canvas.drawBitmap(this, side.toFloat(), top.toFloat(), null)
        // The faint lip where the image sits under the paper.
        canvas.drawRect(
            side.toFloat(), top.toFloat(), (side + width).toFloat(), (top + height).toFloat(),
            Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = width * 0.002f
                color = AndroidColor.argb(50, 0, 0, 0)
            },
        )
        return out
    }

    fun save(context: Context, bitmap: Bitmap): Uri {
        val name = "GRAINY_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Grainy")
            put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: error("Couldn't create a photo in the gallery")
        try {
            resolver.openOutputStream(uri)!!.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    /** Newest photo this app has saved, for the thumbnail at launch. */
    fun latest(context: Context): Uri? {
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("${Environment.DIRECTORY_PICTURES}/Grainy%")
        return runCatching {
            context.contentResolver.query(
                collection, projection, selection, args,
                "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { c ->
                if (c.moveToFirst()) Uri.withAppendedPath(collection, c.getLong(0).toString()) else null
            }
        }.getOrNull()
    }
}

fun Bitmap.scaledToMax(maxEdge: Int): Bitmap {
    val edge = max(width, height)
    if (edge <= maxEdge) return this
    val s = maxEdge.toFloat() / edge
    return Bitmap.createScaledBitmap(this, (width * s).roundToInt(), (height * s).roundToInt(), true)
}
