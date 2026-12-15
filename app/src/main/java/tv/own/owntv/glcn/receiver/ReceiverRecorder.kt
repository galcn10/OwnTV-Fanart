package tv.own.owntv.glcn.receiver

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tv.own.owntv.R

/**
 * glcn: sends a recording to the receiver instead of making this device download it. The channel is found by name
 * among the receiver's own services; the padding the user chose (pre-roll and post-roll) is already inside the
 * window it is given. Says in a toast how it went, because there is no row on this device to show it.
 */
object ReceiverRecorder {
    private var app: Context? = null
    @Volatile private var names: Map<String, String>? = null

    fun init(context: Context) { app = context.applicationContext }

    /** Records [channelName] from [startMs] to [stopMs]; true when the receiver accepted it. */
    suspend fun record(channelName: String, title: String, description: String?, startMs: Long, stopMs: Long): Boolean =
        withContext(Dispatchers.IO) {
            val client = OpenWebifClient(ReceiverStore.config)
            val services = names ?: client.services().getOrNull()?.also { names = it }
            val ref = services?.get(OpenWebifClient.simplify(channelName))
            when {
                services == null -> say(R.string.glcn_rx_error).let { false }
                ref == null -> say(R.string.glcn_rx_nochannel, channelName).let { false }
                else -> client.addTimer(ref, title, startMs / 1000, stopMs / 1000, description.orEmpty())
                    .fold({ say(R.string.glcn_rx_sent); true }, { say(R.string.glcn_rx_error); false })
            }
        }

    /** Forget the channel list, e.g. after the address changed. */
    fun reset() { names = null }

    private fun say(res: Int, vararg args: Any) {
        val ctx = app ?: return
        Handler(Looper.getMainLooper()).post { Toast.makeText(ctx, ctx.getString(res, *args), Toast.LENGTH_LONG).show() }
    }
}
