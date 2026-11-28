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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/** Develops a captured frame on the GPU with the same shader the viewfinder uses. */
object FilmProcessor {

    /** Film doesn't need 50 MP; a ~12 MP negative keeps the grain honest and the GPU happy. */
    private const val MAX_EDGE = 4000

    fun develop(source: Bitmap, look: FilmLook, seed: Float, dateStamp: String?): Bitmap {
        val src = source.scaledToMax(MAX_EDGE)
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
        return developed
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
