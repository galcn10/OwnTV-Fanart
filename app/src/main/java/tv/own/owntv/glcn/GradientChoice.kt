package tv.own.owntv.glcn

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * glcn: the focus gradient's second colour (Settings › Appearance › Accent color › Gradient). The theme's own (Brasa's
 * coral, Ría's green — or none for a theme without one), no gradient at all (the focus in the accent alone), or a
 * colour the person picks — which then works with any theme. Read by [EmberFocus] through MainActivity.
 */
object GradientChoice {
    const val THEME = 0
    const val NONE = 1
    const val CUSTOM = 2

    private const val PREFS = "glcn_gradient"
    private const val KEY_MODE = "mode"
    private const val KEY_COLOR = "color"
    private val DEFAULT_COLOR = Color(0xFFFF8A5C)

    var mode by mutableIntStateOf(THEME)
        private set
    var color by mutableStateOf(DEFAULT_COLOR)
        private set
    private var app: Context? = null

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        runCatching {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            mode = p.getInt(KEY_MODE, THEME).coerceIn(THEME, CUSTOM)
            color = Color(p.getInt(KEY_COLOR, DEFAULT_COLOR.toArgb()))
        }
    }

    fun setMode(m: Int) {
        mode = m.coerceIn(THEME, CUSTOM)
        save()
    }

    fun setColor(c: Color) {
        color = c
        mode = CUSTOM
        save()
    }

    /** The second colour to draw the focus with, from the theme's own [themeSecond]; null = no gradient. */
    fun second(themeSecond: Color?): Color? = when (mode) {
        NONE -> null
        CUSTOM -> color
        else -> themeSecond
    }

    private fun save() {
        runCatching {
            app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
                ?.putInt(KEY_MODE, mode)?.putInt(KEY_COLOR, color.toArgb())?.apply()
        }
    }
}
