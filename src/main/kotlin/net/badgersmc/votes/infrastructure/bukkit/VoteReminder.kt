package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.VoteRepository
import net.badgersmc.votes.application.VoteBroadcaster

/**
 * Repeating broadcast reminding players to vote.
 * Fires every 5 minutes via Bukkit scheduler.
 */
class VoteReminder(
    private val voteRepository: VoteRepository,
    private val lang: LangService,
    private val broadcaster: VoteBroadcaster,
) : Runnable {

    var taskId: Int = -1

    override fun run() {
        val total = voteRepository.getTotalServerVotes()
        broadcaster.broadcastVote(lang.msg("vote.reminder", "total" to total.toString()), includeConsole = false)
    }
}
