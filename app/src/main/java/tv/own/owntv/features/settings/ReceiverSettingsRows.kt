package tv.own.owntv.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.own.owntv.R
import tv.own.owntv.glcn.receiver.OpenWebifClient
import tv.own.owntv.glcn.receiver.ReceiverRecorder
import tv.own.owntv.glcn.receiver.ReceiverStore
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/**
 * glcn: "Record on a receiver" — drawn inside Recording settings. One row opens the connection form; once an
 * address is saved a second row chooses where new recordings go. Nothing shows a brand: any Enigma2 receiver with
 * OpenWebif works, and an empty address leaves recording exactly as it was.
 */
@Composable
internal fun ReceiverSettingsRows() {
    val cfg = ReceiverStore.config
    var open by remember { mutableStateOf(false) }
    KeyedSettingRow(
        icon = OwnTVIcon.REC,
        title = stringResource(R.string.glcn_rx_title),
        desc = stringResource(R.string.glcn_rx_desc),
        value = SettingValue.Opens(cfg.address.takeIf { it.isNotBlank() }),
        onClick = { open = true },
    )
    if (cfg.configured) {
        val options = listOf(stringResource(R.string.glcn_rx_target_device), stringResource(R.string.glcn_rx_target_receiver))
        KeyedSettingRow(
            icon = OwnTVIcon.REC,
            title = stringResource(R.string.glcn_rx_target),
            value = SettingValue.Segmented(options, if (ReceiverStore.target == ReceiverStore.Target.RECEIVER) 1 else 0),
            onClick = {
                ReceiverStore.chooseTarget(
                    if (ReceiverStore.target == ReceiverStore.Target.RECEIVER) ReceiverStore.Target.DEVICE
                    else ReceiverStore.Target.RECEIVER,
                )
            },
        )
    }
    if (open) ReceiverForm(onDismiss = { open = false })
}

@Composable
private fun ReceiverForm(onDismiss: () -> Unit) {
    val start = ReceiverStore.config
    var address by remember { mutableStateOf(start.address) }
    var play by remember { mutableStateOf(start.playAddress) }
    var user by remember { mutableStateOf(start.user) }
    var password by remember { mutableStateOf(start.password) }
    var connectedTo by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(80); runCatching { first.requestFocus() } }

    fun current() = ReceiverStore.Config(address.trim(), play.trim(), user.trim(), password)

    StagePopup(
        onDismiss = onDismiss,
        title = stringResource(R.string.glcn_rx_title),
        body = stringResource(R.string.glcn_rx_desc),
        width = 900.mpx,
        buttons = {
            StageButton(stringResource(R.string.common_cancel), onClick = onDismiss, height = 56.mpx, textSize = 19)
            StageButton(
                stringResource(R.string.glcn_rx_test),
                onClick = {
                    val cfg = current()
                    connectedTo = null; failed = false
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { OpenWebifClient(cfg).ping() }
                        failed = r.isFailure
                        connectedTo = r.getOrNull()
                    }
                },
                height = 56.mpx, textSize = 19,
            )
            StageButton(
                stringResource(R.string.common_save),
                onClick = { ReceiverStore.save(current()); ReceiverRecorder.reset(); onDismiss() },
                height = 56.mpx, textSize = 19, tinted = true,
            )
        },
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.mpx)) {
            StageFieldRow(
                icon = OwnTVIcon.NETWORK, label = stringResource(R.string.glcn_rx_address), value = address,
                onValueChange = { address = it }, placeholder = "192.168.1.50:88",
                keyboardType = KeyboardType.Uri, modifier = Modifier.fillMaxWidth().focusRequester(first),
            )
            StageFieldRow(
                icon = OwnTVIcon.PLAY, label = stringResource(R.string.glcn_rx_play), value = play,
                onValueChange = { play = it }, placeholder = "192.168.1.50:8001",
                keyboardType = KeyboardType.Uri, modifier = Modifier.fillMaxWidth(),
            )
            StageFieldRow(
                icon = OwnTVIcon.PERSON, label = stringResource(R.string.glcn_rx_user), value = user,
                onValueChange = { user = it }, modifier = Modifier.fillMaxWidth(),
            )
            StageFieldRow(
                icon = OwnTVIcon.LOCK, label = stringResource(R.string.glcn_rx_pass), value = password,
                onValueChange = { password = it }, password = true, modifier = Modifier.fillMaxWidth(),
            )
            val note = when {
                failed -> stringResource(R.string.glcn_rx_fail)
                connectedTo != null -> stringResource(R.string.glcn_rx_ok, connectedTo.orEmpty())
                else -> null
            }
            note?.let {
                Text(
                    it, style = stageText(17, 600),
                    color = if (failed) StageColors.Danger else StageColors.Muted,
                    modifier = Modifier.padding(top = 4.mpx),
                )
            }
        }
    }
}
