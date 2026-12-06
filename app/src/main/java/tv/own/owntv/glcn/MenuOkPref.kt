package tv.own.owntv.glcn

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * glcn: how the menu opens a section. Off (the Fanart way): resting on Live TV, Guide, Sports... opens it after a short
 * wait. On (as the original app): moving through the menu only moves the focus, and OK opens the section.
 */
object MenuOkPref {
    var on by mutableStateOf(false)
        private set
    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
        on = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun set(value: Boolean) {
        on = value
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putBoolean(KEY, value)?.apply()
    }

    private const val FILE = "glcn_menu_ok"
    private const val KEY = "on"
}
