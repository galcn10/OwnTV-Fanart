package tv.own.owntv.glcn

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.own.owntv.R
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.ui.stage.StageConfirm

/**
 * glcn: the "For you" Home layout is offered once to who already had the app. A new install picks its layout in the
 * set-up, so it is never asked ([seen] there). Nothing changes unless they say so, and a second question lets it be
 * kept or put back.
 */
object ForYouInvite {
    fun pending(context: Context): Boolean = !prefs(context).getBoolean(KEY, false)
    fun seen(context: Context) { prefs(context).edit().putBoolean(KEY, true).apply() }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private const val FILE = "glcn_foryou_invite"
    private const val KEY = "foryou"
}

private const val FOR_YOU_LAYOUT = 4
private const val INVITE_DELAY_MS = 9_000L

/** glcn: the offer, after the style one has been answered and never over a playing picture ([quiet] false). */
@Composable
fun ForYouInviteOffer(settings: SettingsRepository, quiet: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layout by settings.homeBackdropStyle.collectAsStateWithLifecycle(initialValue = null)
    var ask by remember { mutableStateOf(false) }
    // The layout to go back to after trying; null = not trying.
    var before by remember { mutableStateOf<Int?>(null) }
    var tried by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!ForYouInvite.pending(context) || StyleInvite.pending(context)) return@LaunchedEffect
        delay(INVITE_DELAY_MS)
        if (layout == FOR_YOU_LAYOUT) ForYouInvite.seen(context) else ask = true
    }
    if (ask && quiet && !tried) StageConfirm(
        title = stringResource(R.string.glcn_foryou_invite_title),
        body = stringResource(R.string.glcn_foryou_invite_body),
        confirm = stringResource(R.string.glcn_style_invite_try),
        cancel = stringResource(R.string.glcn_star_later),
        eyebrow = stringResource(R.string.glcn_style_invite_eyebrow),
        onConfirm = {
            ForYouInvite.seen(context)
            before = layout; tried = true
            scope.launch { settings.setHomeBackdropStyle(FOR_YOU_LAYOUT) }
        },
        onCancel = { ForYouInvite.seen(context); ask = false },
    )
    val back = before
    if (tried && back != null) StageConfirm(
        title = stringResource(R.string.glcn_foryou_keep_title),
        body = stringResource(R.string.glcn_foryou_keep_body),
        confirm = stringResource(R.string.glcn_style_keep_yes),
        cancel = stringResource(R.string.glcn_foryou_keep_back),
        onConfirm = { before = null; ask = false },
        onCancel = { before = null; ask = false; scope.launch { settings.setHomeBackdropStyle(back) } },
    )
}
