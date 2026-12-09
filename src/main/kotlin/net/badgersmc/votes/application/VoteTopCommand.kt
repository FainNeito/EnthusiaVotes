package net.badgersmc.votes.application

import net.badgersmc.nexus.i18n.LangService
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.minimessage.MiniMessage
import java.time.YearMonth
import java.time.ZoneOffset

class VoteTopCommand(
    private val voteRepository: VoteRepository,
    private val lang: LangService,
) {
    private val miniMessage = MiniMessage.miniMessage()

    fun monthly(previous: Boolean = false, limit: Int = 10): Component {
        val month = YearMonth.now(ZoneOffset.UTC).minusMonths(if (previous) 1 else 0)
        val start = month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC)
        val end = month.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC)
        val voters = voteRepository.getMonthlyVoters(start, end, limit)
        val lines = mutableListOf(lang.msg("votetop.month_header", "month" to month.toString()))
        if (voters.isEmpty()) lines.add(lang.msg("votetop.month_empty"))
        voters.forEachIndexed { index, entry ->
            lines.add(lang.msg(
                "votetop.month_entry",
                "rank" to (index + 1).toString(),
                "player" to miniMessage.escapeTags(entry.playerName),
                "votes" to entry.votes.toString(),
            ))
        }
        return Component.join(JoinConfiguration.separator(Component.newline()), lines)
    }

    fun execute(): Component {
        val topVoters = voteRepository.getTopVoters(10)

        val lines = mutableListOf(lang.msg("votetop.header"))

        for ((i, stats) in topVoters.withIndex()) {
            val name = miniMessage.escapeTags(
                voteRepository.getLatestVoterName(stats.playerUuid)
                    ?.takeIf { it.isNotBlank() } ?: "Unknown player",
            )
            lines.add(
                lang.msg(
                    "votetop.entry",
                    "rank" to (i + 1).toString(),
                    "player" to name,
                    "uuid" to name, // Compatibility with existing locale overrides.
                    "votes" to stats.totalVotes.toString(),
                    "streak" to stats.currentStreak.toString(),
                )
            )
        }

        return Component.join(JoinConfiguration.separator(Component.newline()), lines)
    }
}
