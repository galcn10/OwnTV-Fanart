package tv.own.owntv.features.shell

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import tv.own.owntv.core.reminder.ReminderManager
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.features.categorylock.rememberDueReminder
import tv.own.owntv.features.epg.ReminderPrompt
import tv.own.owntv.features.epg.reminderEyebrow
import tv.own.owntv.features.profiles.PinOnScreen

/**
 * Programme reminders, on every screen: when one comes up, ask to switch, switch, or only say so (the
 * Programme reminders setting). In picture-in-picture, which has no remote, and over a PIN prompt, which
 * must not be covered, the reminder waits; it is still due afterwards while its programme is on.
 *
 * [onPromptClosed] runs once the question has gone, for the screen behind it to take focus back.
 */
@Composable
internal fun ReminderHost(
    activeProfileId: Long?,
    inPip: Boolean,
    onWatch: (channelId: Long) -> Unit,
    say: (String) -> Unit,
    onPromptClosed: () -> Unit,
    /** glcn: a film or an episode is on — reminders wait (see filmHoldsReminders). */
    held: Boolean = false,
    /** glcn: the reminder's channel is the one already on screen. */
    alreadyOn: (tv.own.owntv.core.database.entity.ReminderEntity) -> Boolean = { false },
    fullScreen: Boolean = false,
    /** glcn: how to accept the card on screen; null when there is none. The shell's keys call it. */
    onAccept: ((() -> Unit)?) -> Unit = {},
) {
    val reminders = koinInject<ReminderManager>()
    val settings = koinInject<SettingsRepository>()
    // Null until read: acting on a default first would ask a user who chose "switch" or "only say so".
    val mode by settings.reminderMode.collectAsStateWithLifecycle(null)
    val due = rememberDueReminder(activeProfileId).takeUnless { inPip || PinOnScreen.shown || held }
    val scope = rememberCoroutineScope()
    val line = due?.let { listOf(it.title, reminderEyebrow(it)).joinToString(" · ") }

    LaunchedEffect(due?.id, mode) {
        val reminder = due ?: return@LaunchedEffect
        if (alreadyOn(reminder)) { reminders.dismiss(reminder.id); return@LaunchedEffect }
        when (mode) {
            SettingsRepository.ReminderMode.SWITCH -> {
                onWatch(reminder.channelId)
                reminders.dismiss(reminder.id)
            }
            SettingsRepository.ReminderMode.NOTIFY -> {
                line?.let(say)
                reminders.dismiss(reminder.id)
            }
            SettingsRepository.ReminderMode.ASK, null -> Unit
        }
    }

    // glcn: a small card that takes no focus, in place of a window over what is being watched.
    val card = due?.takeIf { mode == SettingsRepository.ReminderMode.ASK && !alreadyOn(it) }
    DisposableEffect(card?.id) {
        onAccept(card?.let { r -> { scope.launch { reminders.dismiss(r.id) }; onWatch(r.channelId) } })
        onDispose { onAccept(null) }
    }
    if (card != null) {
        tv.own.owntv.glcn.ReminderCard(
            reminder = card,
            eyebrow = reminderEyebrow(card),
            keyHint = if (fullScreen) "OK" else "\u23EF",
            onDismiss = { scope.launch { reminders.dismiss(card.id) } },
        )
    }
}

private const val PROMPT_CLOSE_MS = 60L
