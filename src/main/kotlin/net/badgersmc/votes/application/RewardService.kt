package net.badgersmc.votes.application

import net.badgersmc.nexus.i18n.LangService
import net.kyori.adventure.text.Component
import java.util.UUID

class RewardService(
    private val voteRepository: VoteRepository,
    private val votePartyService: VotePartyService,
    private val lang: LangService,
    private val config: VoteSettings,
) {
    companion object {
        /** How long the mining multiplier lasts after activation (millis). */
        const val MULTIPLIER_DURATION_MS: Long = 20 * 60 * 1000L  // 20 minutes per daily vote
    }

    /**
     * Called after every vote. Activates (or refreshes) the mining multiplier
     * for [MULTIPLIER_DURATION_MS] whenever the player's streak is 3+.
     * Returns true if the multiplier was just activated/refreshed.
     */
    fun tryActivateMultiplier(uuid: UUID, streak: Int): Boolean {
        if (streak >= 3) {
            voteRepository.activateMultiplier(uuid)
            return true
        }
        return false
    }

    /**
     * Returns the current mining multiplier. Only active if [MULTIPLIER_DURATION_MS]
     * hasn't elapsed since the last activation. VoteParty multiplier always stacks.
     * The all-sites bonus is added on top for the same duration after completion,
     * whatever the player's streak.
     */
    fun getMiningMultiplier(uuid: UUID): Double {
        val stats = voteRepository.getStats(uuid)
        val elapsed = System.currentTimeMillis() - stats.multiplierActivatedAt
        val streakMult = if (stats.multiplierActivatedAt > 0 && elapsed < MULTIPLIER_DURATION_MS) {
            streakMultiplier(stats.currentStreak)
        } else {
            1.0
        }
        val completedAt = voteRepository.getAllSitesCompletedAt(uuid)
        val allSitesBonus = if (completedAt > 0 && System.currentTimeMillis() - completedAt < MULTIPLIER_DURATION_MS) {
            config.allSitesBonusMultiplier
        } else {
            0.0
        }
        return streakMult * votePartyService.getCurrentMultiplier() + allSitesBonus
    }

    fun streakMultiplier(streak: Int): Double = when {
        streak >= 30 -> 3.0
        streak >= 7  -> 2.0
        streak >= 3  -> 1.5
        else         -> 1.0
    }

    fun buildVoteMessage(
        playerName: String,
        gold: Int,
        multiplier: Double,
        streak: Int,
        serverTotalVotes: Int,
        serviceName: String,
    ): Component {
        return if (multiplier > 1.0) {
            lang.msg(
                "voteparty.reward_message_multiplier",
                "player" to playerName,
                "service" to serviceName,
                "multiplier" to multiplier.toString(),
                "server_total" to serverTotalVotes.toString(),
                "streak" to streak.toString(),
            )
        } else {
            lang.msg(
                "voteparty.reward_message",
                "player" to playerName,
                "service" to serviceName,
                "server_total" to serverTotalVotes.toString(),
                "streak" to streak.toString(),
            )
        }
    }
}
