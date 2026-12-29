package net.badgersmc.votes.application

import net.badgersmc.votes.domain.MonthlyVoter
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

/** The /votetop month standings, plus earlier months, as plain names and counts for the website. */
class WebsiteVoteStandings(private val repository: VoteRepository) {
    private var historyFor: YearMonth? = null
    private var history: List<Map<String, Any>> = emptyList()

    /** Reads the database, so call it off the server thread. */
    @Synchronized
    fun at(now: Instant): Map<String, Any> {
        val current = YearMonth.from(now.atOffset(ZoneOffset.UTC))
        if (historyFor != current) {
            // Finished months no longer change, so read them once.
            history = earlierMonths(current)
            historyFor = current
        }
        return mapOf("month" to current.toString(), "items" to standings(current), "history" to history)
    }

    private fun earlierMonths(current: YearMonth): List<Map<String, Any>> {
        val first = repository.getFirstVoteAt() ?: return emptyList()
        val oldest = maxOf(YearMonth.from(first.atOffset(ZoneOffset.UTC)), current.minusMonths(MAX_MONTHS))
        return generateSequence(current.minusMonths(1)) { it.minusMonths(1) }
            .takeWhile { it >= oldest }
            .map { it to standings(it) }
            .filter { (_, voters) -> voters.isNotEmpty() }
            .map { (month, voters) -> mapOf("month" to month.toString(), "items" to voters) }
            .toList()
    }

    private fun standings(month: YearMonth): List<Map<String, Any>> =
        repository.getMonthlyVoters(start(month), start(month.plusMonths(1)), PLACES).map(::publicVoter)

    private fun publicVoter(voter: MonthlyVoter): Map<String, Any> = mapOf(
        "name" to (voter.playerName.takeIf(PUBLIC_NAME::matches) ?: "Unknown player"),
        "votes" to voter.votes,
    )

    private fun start(month: YearMonth): Instant = month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC)

    private companion object {
        const val PLACES = 10
        const val MAX_MONTHS = 120L

        // Voting sites pass on whatever was typed. The website refuses standings with any other characters.
        val PUBLIC_NAME = Regex("""(?=.*\S)[\p{L}\p{N}_. *-]{1,40}""")
    }
}
