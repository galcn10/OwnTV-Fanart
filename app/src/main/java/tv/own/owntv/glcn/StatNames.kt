package tv.own.owntv.glcn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringArrayResource
import tv.own.owntv.R

/** glcn: a match statistic in the user's language — ESPN names them in English ("Goal Difference"). */
object StatNames {
    @Composable
    fun of(label: String): String {
        val keys = stringArrayResource(R.array.glcn_stat_keys)
        val names = stringArrayResource(R.array.glcn_stat_names)
        val map = remember(keys, names) { keys.zip(names).toMap() }
        return map[label.trim().lowercase()] ?: label
    }
}
