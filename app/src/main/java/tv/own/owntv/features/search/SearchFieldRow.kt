package tv.own.owntv.features.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import tv.own.owntv.R
import tv.own.owntv.ui.stage.StageSearchField

/** Search's field with its microphone. ▼ from either goes to [focusDown]. */
@Composable
internal fun SearchFieldRow(
    query: String,
    onQueryChange: (String) -> Unit,
    fieldFocus: FocusRequester,
    focusDown: FocusRequester,
    modifier: Modifier = Modifier,
) {
    // glcn: words typed on the paired phone become the query.
    val typed = VoiceTrigger.typed.value
    androidx.compose.runtime.LaunchedEffect(typed) {
        if (typed != null) { onQueryChange(typed); VoiceTrigger.typed.value = null }
    }
    StageSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.search_field_hint),
        modifier = modifier.focusProperties { down = focusDown },
        fieldModifier = Modifier.focusRequester(fieldFocus),
    )
}
