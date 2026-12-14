package tv.own.owntv.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.glcn.ratings.MdbListStore
import tv.own.owntv.ui.components.OwnTVIcon

/** glcn: the MDBList key, beside TMDB's own settings. Saved as it is typed and kept sealed on the device. */
@Composable
internal fun MdbListSettingsRow() {
    val title = stringResource(R.string.glcn_mdb_title)
    StageFieldRow(
        icon = OwnTVIcon.STAR,
        label = title,
        value = MdbListStore.key,
        onValueChange = { MdbListStore.save(it) },
        placeholder = stringResource(R.string.glcn_mdb_placeholder),
        password = true,
        help = SettingHelp(title, stringResource(R.string.glcn_mdb_help)),
    )
}

/** glcn: how the scores are drawn — with the service's name or with its mark. */
@Composable
internal fun MdbListStyleRow() {
    val title = stringResource(R.string.glcn_mdb_style_title)
    StageSettingRow(
        icon = OwnTVIcon.STAR,
        title = title,
        desc = stringResource(R.string.glcn_mdb_style_desc),
        value = SettingValue.Choice(stringResource(
            when (MdbListStore.look) {
                MdbListStore.LOOK_MARKS -> R.string.glcn_mdb_style_icons
                MdbListStore.LOOK_LOGOS -> R.string.glcn_mdb_style_logos
                else -> R.string.glcn_mdb_style_text
            },
        )),
        onClick = { MdbListStore.cycleLook() },
        help = SettingHelp(title, stringResource(R.string.glcn_mdb_style_desc)),
    )
}
