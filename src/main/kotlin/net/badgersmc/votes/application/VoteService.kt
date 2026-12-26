package net.badgersmc.votes.application

import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.domain.PlayerStats
import net.badgersmc.votes.domain.VoteParty
import net.badgersmc.votes.domain.VoteRecord
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Sound
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class VoteService(
    private val repo: VoteRepository,
    private val rewardService: RewardService,
    private val broadcaster: VoteBroadcaster,
    private val goldDelivery: GoldDelivery,
    private val votePartyService: VotePartyService,
    private val config: VoteSettings,
    private val lang: LangService,
) {
    private val voteSound: Sound by lazy { parseSound(config.voteSound) }
    private val allSitesSound: Sound by lazy { parseSound(config.allSitesSound) }

    private fun parseSound(name: String): Sound = try {
        Sound.valueOf(name.uppercase())
    } catch (_: IllegalArgumentException) {
        Sound.ENTITY_EXPERIENCE_ORB_PICKUP
    }

    fun processVote(playerName: String, playerUuid: UUID, serviceName: String): VoteResult {
        val stats = repo.getStats(playerUuid)

        var gold = (config.minGold..config.maxGold).random()
        val record = VoteRecord(
            playerUuid = playerUuid,
            playerName = playerName,
            serviceName = serviceName,
            goldAwarded = gold,
        )
        repo.saveVote(record)

        val player = Bukkit.getPlayer(playerUuid)
        if (player != null) {
            // Audio cue for individual vote (tabbed-out voters)
            try { player.playSound(player.location, voteSound, 1.0f, 1.0f) } catch (_: Exception) {}
        }

        // Awarded online or offline, but only once per day.
        if (completesAllSites(playerUuid, record.timestamp)) {
            repo.recordAllSitesCompletion(playerUuid, record.timestamp.toEpochMilli())
            gold += config.allSitesBonusGold
            if (player != null) {
                try { player.playSound(player.location, allSitesSound, 1.0f, 1.0f) } catch (_: Exception) {}
                val bonusMsg = lang.msg("voteparty.all_sites_bonus", "bonus" to config.allSitesBonusGold.toString())
                player.sendMessage(bonusMsg)
            }
        }

        if (player != null) {
            goldDelivery.deliver(playerUuid, gold)
        } else {
            repo.queueOfflineGold(playerUuid, gold)
        }

        // VoteParty: check if party just activated (AFTER saving vote, so threshold voter gets bonus)
        val partyState = votePartyService.onVote()
        if (partyState.justActivated) {
            val partyMsg = lang.msg(
                "voteparty.broadcast",
                "minutes" to config.votePartyDurationMinutes.toString(),
            )
            broadcaster.broadcastVoteParty(partyMsg)
        }

        // Activate/refresh mining multiplier if streak is 3+ (lasts 20m)
        val newStats = repo.getStats(playerUuid)
        rewardService.tryActivateMultiplier(playerUuid, newStats.currentStreak)

        val multiplier = rewardService.getMiningMultiplier(playerUuid)

        val message = rewardService.buildVoteMessage(
            playerName,
            gold,
            multiplier,
            newStats.currentStreak,
            repo.getTotalServerVotes(),
            serviceName,
        )
        broadcaster.broadcastVote(message)

        return VoteResult(
            record = record,
            stats = newStats,
            gold = gold,
            multiplier = multiplier,
            streak = newStats.currentStreak,
            broadcastMessage = message,
        )
    }

    private fun completesAllSites(uuid: UUID, now: Instant): Boolean {
        // Only sites with a Votifier service name can be checked for a vote.
        val trackedServices = config.voteSites.map { it.serviceName }.filter { it.isNotBlank() }
        if (trackedServices.isEmpty()) return false
        val completedAt = repo.getAllSitesCompletedAt(uuid)
        if (completedAt > 0 && dayOf(Instant.ofEpochMilli(completedAt)) == dayOf(now)) return false
        return repo.getTodaysServices(uuid).containsAll(trackedServices)
    }

    private fun dayOf(instant: Instant): LocalDate = LocalDate.ofInstant(instant, ZoneId.systemDefault())
}

data class VoteResult(
    val record: VoteRecord,
    val stats: PlayerStats,
    val gold: Int,
    val multiplier: Double,
    val streak: Int,
    val broadcastMessage: Component,
)
