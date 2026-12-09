package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.votes.application.VoteTopCommand
import net.kyori.adventure.text.Component
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.plugin.java.JavaPlugin

class VoteTopBukkitCommand(
    private val voteTopCommand: VoteTopCommand,
    private val plugin: JavaPlugin,
) : Command("votetop") {
    init {
        permission = "enthusiavotes.vote"
    }

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (!testPermission(sender)) return true
        val mode = args.singleOrNull()?.lowercase() ?: if (args.isEmpty()) "lifetime" else ""
        if (mode == "announce" && !sender.hasPermission("enthusiavotes.admin")) {
            sender.sendMessage(Component.text("You do not have permission to announce vote standings."))
            return true
        }
        if (mode !in setOf("lifetime", "month", "lastmonth", "announce")) {
            sender.sendMessage(Component.text("Usage: /votetop [month|lastmonth]"))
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
                if (mode == "announce") plugin.server.broadcast(message)
                else sender.sendMessage(message)
            })
        })
        return true
    }
}
