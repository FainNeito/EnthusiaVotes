package net.badgersmc.votes.application

import net.badgersmc.votes.domain.PlayerStats
import net.badgersmc.votes.domain.VotePartyState
import net.badgersmc.votes.domain.VoteRecord
import java.time.Instant
import net.badgersmc.votes.domain.MonthlyVoter
import java.util.UUID

interface VoteRepository {
    fun hasNameMcReward(uuid: UUID): Boolean
    fun recordNameMcReward(uuid: UUID): Boolean
    fun queueNameMcGold(uuid: UUID, addressKey: String, amount: Int): Boolean
    fun takeNameMcGold(uuid: UUID): Int
    fun restoreNameMcGold(uuid: UUID, amount: Int)
    fun saveVote(record: VoteRecord)
    fun activateMultiplier(uuid: UUID): PlayerStats
    fun getStats(uuid: UUID): PlayerStats
    fun getTotalVotes(uuid: UUID): Int
    fun getTopVoters(limit: Int): List<PlayerStats>
    fun getLatestVoterName(uuid: UUID): String?
    fun getMutedVoteBroadcasts(): Set<UUID>
    fun setVoteBroadcasts(uuid: UUID, enabled: Boolean)
    fun getMonthlyVoters(start: Instant, end: Instant, limit: Int): List<MonthlyVoter>
    /** When the oldest recorded vote was cast, or null if there are none. */
    fun getFirstVoteAt(): Instant?
    fun getTotalServerVotes(): Int
    fun getTodaysServices(uuid: UUID): Set<String>
    /** Epoch millis of the player's latest all-sites completion, or 0 if none. */
    fun getAllSitesCompletedAt(uuid: UUID): Long
    fun recordAllSitesCompletion(uuid: UUID, completedAt: Long)
    fun savePartyState(state: VotePartyState)
    fun loadPartyState(): VotePartyState?
    fun queueOfflineGold(uuid: UUID, gold: Int)
    fun getPendingOfflineGold(uuid: UUID): Int?
    fun clearOfflineGold(uuid: UUID)
}
