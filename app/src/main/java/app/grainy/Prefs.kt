package app.grainy

import android.content.Context
import androidx.core.content.edit
import app.grainy.camera.FlashSetting

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("grainy", Context.MODE_PRIVATE)

    var stock: Int
        get() = sp.getInt("stock", 0)
        set(v) = sp.edit { putInt("stock", v) }

    var flash: FlashSetting
        get() = FlashSetting.entries.getOrElse(sp.getInt("flash", 0)) { FlashSetting.Off }
        set(v) = sp.edit { putInt("flash", v.ordinal) }

    var dateStamp: Boolean
        get() = sp.getBoolean("date", true)
        set(v) = sp.edit { putBoolean("date", v) }

    /** Exposures taken on the current 36-frame roll. */
    var frames: Int
        get() = sp.getInt("frames", 0)
        set(v) = sp.edit { putInt("frames", v) }
}
