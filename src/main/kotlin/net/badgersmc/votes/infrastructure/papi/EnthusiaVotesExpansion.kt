package net.badgersmc.votes.infrastructure.papi

import me.clip.placeholderapi.expansion.PlaceholderExpansion
import net.badgersmc.votes.application.VotePartyService
import net.badgersmc.votes.application.VoteRepository
import net.badgersmc.votes.domain.PlayerStats
import org.bukkit.OfflinePlayer

class EnthusiaVotesExpansion(
    private val voteRepository: VoteRepository,
    private val votePartyService: VotePartyService,
) : PlaceholderExpansion() {
    private val statsCache = PlaceholderReadCache<PlayerStats>()
    private val verifiedCache = PlaceholderReadCache<Boolean>()

    override fun getIdentifier(): String = "enthusiavotes"
    override fun getAuthor(): String = "BadgersMC"
    override fun getVersion(): String = "0.1.0"
    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        if (player == null) return null

        val id = player.uniqueId
        fun stats() = statsCache.read(id) { voteRepository.getStats(id) }

        return when (params.lowercase()) {
            "namemc_verified" -> if (verifiedCache.read(id) { voteRepository.hasNameMcReward(id) }) "1" else "0"
            "total" -> stats().totalVotes.toString()
            "streak" -> stats().currentStreak.toString()
            "best_streak" -> stats().bestStreak.toString()
            "party_active" -> if (votePartyService.isPartyActive()) "true" else "false"
            "party_votes" -> votePartyService.getCurrentVotes().toString()
            "party_needed" -> votePartyService.getVotesNeeded().toString()
            "party_remaining" -> votePartyService.getRemainingVotes().toString()
            else -> null
        }
    }
}
