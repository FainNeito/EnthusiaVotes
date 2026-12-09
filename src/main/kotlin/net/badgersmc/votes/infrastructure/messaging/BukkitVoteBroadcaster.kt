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

    override fun broadcastVote(message: Component) {
        val server = Bukkit.getServer()
        server.consoleSender.sendMessage(message)
        server.onlinePlayers.filter { broadcastsEnabled(it.uniqueId) }.forEach { it.sendMessage(message) }
    }

    override fun broadcastVoteParty(message: Component) {
        broadcastVote(message)
    }
}
