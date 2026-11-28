package app.grainy

import android.content.Context
import androidx.core.content.edit
import app.grainy.camera.FlashSetting
import app.grainy.film.Tuning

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

    fun tuning(id: String): Tuning =
        sp.getString("tune_$id", null)
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 4 }
            ?.let { Tuning(it[0], it[1], it[2], it[3]) }
            ?: Tuning()

    fun setTuning(id: String, t: Tuning) =
        sp.edit { putString("tune_$id", "${t.strength},${t.grain},${t.fade},${t.warmth}") }
}
