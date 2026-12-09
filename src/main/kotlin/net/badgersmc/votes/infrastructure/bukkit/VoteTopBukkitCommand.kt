package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.votes.application.VoteTopCommand
import net.badgersmc.votes.application.VoteBroadcaster
import net.kyori.adventure.text.Component
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.plugin.java.JavaPlugin

class VoteTopBukkitCommand(
    private val voteTopCommand: VoteTopCommand,
    private val plugin: JavaPlugin,
    private val broadcaster: VoteBroadcaster,
) : Command("votetop") {
    init {
        permission = "enthusiavotes.vote"
    }

    override fun tabComplete(sender: CommandSender, alias: String, args: Array<out String>): List<String> {
        if (args.size != 1 || !testPermissionSilent(sender)) return emptyList()
        val options = mutableListOf("lifetime", "month", "lastmonth")
        if (sender.hasPermission("enthusiavotes.admin")) options.add("announce")
        return options.filter { it.startsWith(args[0], ignoreCase = true) }
    }

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (!testPermission(sender)) return true
        val mode = args.singleOrNull()?.lowercase() ?: if (args.isEmpty()) "lifetime" else ""
        if (mode == "announce" && !sender.hasPermission("enthusiavotes.admin")) {
            sender.sendMessage(Component.text("You do not have permission to announce vote standings."))
            return true
        }
        if (mode !in setOf("lifetime", "month", "lastmonth", "announce")) {
            sender.sendMessage(Component.text("Usage: /votetop [lifetime|month|lastmonth]"))
            return true
        }

        val scheduler = plugin.server.scheduler
        scheduler.runTaskAsynchronously(plugin, Runnable {
            val message = when (mode) {
                "month" -> voteTopCommand.monthly()
                "lastmonth" -> voteTopCommand.monthly(previous = true)
                "announce" -> voteTopCommand.monthly(previous = true, limit = 3)
                else -> voteTopCommand.execute()
            }
            scheduler.runTask(plugin, Runnable {
                if (mode == "announce") broadcaster.broadcastVote(message)
                else sender.sendMessage(message)
            })
        })
        return true
    }
}
