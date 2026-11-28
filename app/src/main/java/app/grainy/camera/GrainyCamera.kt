package app.grainy.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

enum class FlashSetting(val label: String, val mode: Int) {
    Off("OFF", ImageCapture.FLASH_MODE_OFF),
    Auto("AUTO", ImageCapture.FLASH_MODE_AUTO),
    On("ON", ImageCapture.FLASH_MODE_ON);

    fun next() = entries[(ordinal + 1) % entries.size]
}

/** Thin wrapper over CameraX: one preview, one still capture, 4:3 throughout. */
class GrainyCamera(private val context: Context) {

    private val worker = Executors.newSingleThreadExecutor()
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK

    var zoom by mutableFloatStateOf(1f)
        private set
    var minZoom by mutableFloatStateOf(1f)
        private set
    var maxZoom by mutableFloatStateOf(1f)
        private set
    var hasFlash by mutableStateOf(false)
        private set

    var targetRotation: Int = Surface.ROTATION_0
        set(value) {
            field = value
            imageCapture?.targetRotation = value
        }

    suspend fun bind(owner: LifecycleOwner, previewView: PreviewView, facing: Int, flash: FlashSetting) {
        val provider = provider()
        lensFacing = facing
        val resolution = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val preview = Preview.Builder().setResolutionSelector(resolution).build()
        preview.setSurfaceProvider(previewView.surfaceProvider)
        val capture = ImageCapture.Builder()
            .setResolutionSelector(resolution)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(targetRotation)
            .build()
        val selector = CameraSelector.Builder().requireLensFacing(facing).build()

        provider.unbindAll()
        val bound = provider.bindToLifecycle(owner, selector, preview, capture)
        camera = bound
        imageCapture = capture
        hasFlash = bound.cameraInfo.hasFlashUnit()
        setFlash(flash)

        val state = bound.cameraInfo.zoomState.value
        minZoom = state?.minZoomRatio ?: 1f
        maxZoom = state?.maxZoomRatio ?: 1f
        zoomTo(1f)
    }

    fun setFlash(flash: FlashSetting) {
        imageCapture?.flashMode = if (hasFlash) flash.mode else ImageCapture.FLASH_MODE_OFF
    }

    fun zoomTo(ratio: Float) {
        zoom = ratio.coerceIn(minZoom, maxZoom)
        camera?.cameraControl?.setZoomRatio(zoom)
    }

    fun zoomBy(factor: Float) = zoomTo(zoom * factor)

    fun focus(previewView: PreviewView, x: Float, y: Float) {
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point)
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    /** Captures a still, upright and mirrored like the preview for the selfie camera. */
    suspend fun takePicture(): Bitmap {
        val capture = imageCapture ?: error("Camera isn't ready")
        val mirror = lensFacing == CameraSelector.LENS_FACING_FRONT
        return suspendCancellableCoroutine { cont ->
            capture.takePicture(worker, object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val raw = image.toBitmap()
                        cont.resume(raw.oriented(image.imageInfo.rotationDegrees, mirror))
                    } catch (t: Throwable) {
                        cont.resumeWithException(t)
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resumeWithException(exception)
                }
            })
        }
    }

    fun release() {
        cameraProvider?.unbindAll()
        camera = null
        imageCapture = null
        worker.shutdown()
    }

    private var cameraProvider: ProcessCameraProvider? = null

    private suspend fun provider(): ProcessCameraProvider = cameraProvider ?: suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                cont.resume(future.get().also { cameraProvider = it })
            } catch (t: Throwable) {
                cont.resumeWithException(t)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun Bitmap.oriented(degrees: Int, mirror: Boolean): Bitmap {
        if (degrees == 0 && !mirror) return this
        val m = Matrix()
        m.postRotate(degrees.toFloat())
        if (mirror) m.postScale(-1f, 1f)
        return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
    }
}
