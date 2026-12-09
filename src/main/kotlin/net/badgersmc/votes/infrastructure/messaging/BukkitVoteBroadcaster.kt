package net.badgersmc.votes.infrastructure.messaging

import net.badgersmc.votes.application.VoteBroadcaster
import net.badgersmc.votes.application.VoteRepository
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import java.util.UUID

class BukkitVoteBroadcaster(private val repository: VoteRepository) : VoteBroadcaster {
    private val muted = repository.getMutedVoteBroadcasts().toMutableSet()

    fun broadcastsEnabled(playerId: UUID): Boolean = playerId !in muted

    fun setBroadcasts(playerId: UUID, enabled: Boolean) {
        repository.setVoteBroadcasts(playerId, enabled)
        if (enabled) muted.remove(playerId) else muted.add(playerId)
    }

    override fun broadcastVote(message: Component, includeConsole: Boolean) {
        val server = Bukkit.getServer()
        if (includeConsole) server.consoleSender.sendMessage(message)
        for (player in server.onlinePlayers) {
            if (broadcastsEnabled(player.uniqueId)) player.sendMessage(message)
        }
    }

    override fun broadcastVoteParty(message: Component) {
        broadcastVote(message)
    }
}
