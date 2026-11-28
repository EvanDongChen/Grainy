package app.grainy

import android.content.Context
import androidx.core.content.edit
import app.grainy.camera.Drive
import app.grainy.camera.FlashSetting
import app.grainy.film.Tuning

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("grainy", Context.MODE_PRIVATE)

    /** Id of the loaded film. Older versions stored an index into the original seven. */
    var stock: String
        get() = sp.getString("stock_id", null)
            ?: LegacyStocks.getOrElse(sp.getInt("stock", 0)) { LegacyStocks[0] }
        set(v) = sp.edit { putString("stock_id", v) }

    var drive: Drive
        get() = Drive.entries.getOrElse(sp.getInt("drive", 0)) { Drive.Single }
        set(v) = sp.edit { putInt("drive", v.ordinal) }

    /** Self-timer delay in seconds: 3 or 10. */
    var timer: Int
        get() = sp.getInt("timer", 3)
        set(v) = sp.edit { putInt("timer", v) }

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

private val LegacyStocks = listOf("golden", "pacific", "noir", "cine", "chroma", "instant", "throwaway")
