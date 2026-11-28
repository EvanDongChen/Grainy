package app.grainy

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import android.net.Uri
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import app.grainy.film.Tunings
import app.grainy.ui.CameraScreen
import app.grainy.ui.DarkroomScreen
import app.grainy.ui.PermissionScreen
import app.grainy.ui.theme.GrainyTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

class MainActivity : ComponentActivity() {

    private val shutter = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { GrainyTheme { GrainyApp(shutter) } }
    }

    // Volume keys fire the shutter, like every good camera app.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (event.repeatCount == 0) shutter.tryEmit(Unit)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun GrainyApp(shutter: SharedFlow<Unit>) {
    val context = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

    var hasCamera by remember { mutableStateOf(granted()) }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCamera = it
        asked = true
    }
    // The user may grant access from system settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasCamera = granted() }

    val prefs = remember { Prefs(context) }
    val tunings = remember { Tunings(prefs) }
    var importing by remember { mutableStateOf<Uri?>(null) }

    AnimatedContent(
        targetState = hasCamera,
        transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(300)) },
        label = "root",
    ) { ready ->
        if (ready) {
            // The darkroom rises over the camera like a print tray; the camera is released meanwhile.
            AnimatedContent(
                targetState = importing,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInVertically(tween(420)) { it / 8 } + fadeIn(tween(320))) togetherWith fadeOut(tween(250))
                    } else {
                        fadeIn(tween(320)) togetherWith (slideOutVertically(tween(320)) { it / 8 } + fadeOut(tween(250)))
                    }
                },
                label = "screen",
            ) { uri ->
                if (uri == null) {
                    CameraScreen(shutter, prefs, tunings, onImport = { importing = it })
                } else {
                    DarkroomScreen(uri, prefs, tunings, onClose = { importing = null })
                }
            }
        } else {
            PermissionScreen(
                deniedBefore = asked,
                onRequest = { launcher.launch(Manifest.permission.CAMERA) },
            )
        }
    }
}
