package tv.own.owntv.glcn

import tv.own.owntv.R
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.core.sports.model.Sport

/**
 * glcn: the closing rounds of a tennis tournament, read from the matches the feed already gives. ESPN lists a
 * tournament whole rather than only the day's play, and every match carries its round after its grouping
 * ("Men's Singles · Quarterfinals"), so the draw needs no source of its own.
 *
 * It shows the last eight. A Grand Slam draw is 128 players over seven rounds, which no television screen
 * reads well from the sofa, and the quarter-finals on is the part anyone looks at; a tournament with fewer
 * rounds — an eight-player finals, a six-player exhibition — simply fills what it has. Only one grouping is
 * drawn at a time, because the men's singles, the women's singles and the doubles are different draws: the
 * one furthest along wins, which through a tournament is the one being played for.
 */
object TennisDraw {

    /** The rounds drawn, in the order they are played. */
    enum class Round(val label: Int) {
        QUARTER(R.string.glcn_draw_quarters),
        SEMI(R.string.glcn_draw_semis),
        FINAL(R.string.glcn_draw_final),
    }

    /** One grouping's closing rounds; [rounds] holds only the rounds that have matches, in playing order. */
    data class Draw(val grouping: String?, val rounds: List<Pair<Round, List<Match>>>)

    /**
     * The draw of [matches], or null when they are not a tennis tournament or none of them is a closing round
     * (early in a fortnight there is nothing to draw yet).
     */
    fun of(matches: List<Match>): Draw? {
        val tennis = matches.filter { it.sport == Sport.TENNIS }
        if (tennis.isEmpty()) return null
        val best = tennis.groupBy { grouping(it.subtitle) }
            .maxByOrNull { (_, ms) -> ms.count { roundOf(it.subtitle) != null } }
            ?.takeIf { (_, ms) -> ms.any { roundOf(it.subtitle) != null } }
            ?: return null
        val rounds = Round.entries.mapNotNull { r ->
            best.value.filter { roundOf(it.subtitle) == r }
                .takeIf { it.isNotEmpty() }
                ?.let { r to it.sortedBy { m -> m.startMs } }
        }
        return if (rounds.isEmpty()) null else Draw(best.key.ifEmpty { null }, rounds)
    }

    /** What is drawn of a match's subtitle — "Men's Singles · Quarterfinals" — before the round. */
    private fun grouping(subtitle: String?): String = split(subtitle).first

    /**
     * The round a match belongs to, or null for an earlier one. The quarter-finals and the semi-finals are
     * asked for first: "final" is inside both of their names.
     */
    internal fun roundOf(subtitle: String?): Round? {
        val name = split(subtitle).second.lowercase().replace("-", "").replace(" ", "")
        return when {
            name.isEmpty() -> null
            name.startsWith("quarterfinal") -> Round.QUARTER
            name.startsWith("semifinal") -> Round.SEMI
            name == "final" || name == "finals" -> Round.FINAL
            else -> null
        }
    }

    /** A subtitle split into its grouping and its round; a subtitle of one part is the round alone. */
    private fun split(subtitle: String?): Pair<String, String> {
        val s = subtitle.orEmpty()
        val cut = s.lastIndexOf(SEPARATOR)
        return if (cut < 0) "" to s.trim() else s.substring(0, cut).trim() to s.substring(cut + SEPARATOR.length).trim()
    }

    private const val SEPARATOR = " · "
}
