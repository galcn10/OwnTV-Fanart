package tv.own.owntv.glcn

import android.os.SystemClock
import android.view.KeyEvent

/**
 * glcn: a long OK that opens something (a title's page from Home, say) must not also press what is under the finger
 * on the new page. The key is still held: its repeats reach the page's Play button, and its release then counts as
 * a click. Once a long click has fired, the held OK's repeats and its release are swallowed until it is let go.
 */
object LongOkGuard {
    private var armedAt = 0L

    fun arm() { armedAt = SystemClock.uptimeMillis() }

    /** True when the event is the held OK's tail and must go no further. */
    fun onKey(e: KeyEvent): Boolean {
        if (armedAt == 0L) return false
        if (SystemClock.uptimeMillis() - armedAt > HOLD_MS) { armedAt = 0L; return false }
        if (e.keyCode != KeyEvent.KEYCODE_DPAD_CENTER && e.keyCode != KeyEvent.KEYCODE_ENTER && e.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER) return false
        return when {
            e.action == KeyEvent.ACTION_UP -> { armedAt = 0L; true }
            e.action == KeyEvent.ACTION_DOWN && e.repeatCount > 0 -> true
            else -> false
        }
    }

    private const val HOLD_MS = 8_000L
}
