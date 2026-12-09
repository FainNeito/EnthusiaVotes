package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.VoteCommand
import net.badgersmc.votes.infrastructure.form.BedrockVoteForm
import net.badgersmc.votes.infrastructure.messaging.BukkitVoteBroadcaster
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.util.Locale
import java.util.logging.Level

class VoteBukkitCommand(
    private val voteCommand: VoteCommand,
    private val bedrockForm: BedrockVoteForm,
    private val lang: LangService,
    private val broadcasts: BukkitVoteBroadcaster,
) : Command("vote") {
    override fun tabComplete(sender: CommandSender, alias: String, args: Array<out String>): List<String> {
        if (sender !is Player || !sender.hasPermission("enthusiavotes.vote")) return emptyList()
        val options = when {
            args.size == 1 -> listOf("broadcasts")
            args.size == 2 && args[0].equals("broadcasts", ignoreCase = true) -> listOf("on", "off")
            else -> return emptyList()
        }
        return options.filter { it.startsWith(args.last().lowercase(Locale.ROOT)) }
    }

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (sender !is Player) {
            sender.sendMessage(lang.msg("error.players_only"))
            return true
        }

        if (args.firstOrNull().equals("broadcasts", ignoreCase = true)) {
            if (!sender.hasPermission("enthusiavotes.vote")) return true
            val enabled = when {
                args.size == 1 -> !broadcasts.broadcastsEnabled(sender.uniqueId)
                args.size == 2 && args[1].equals("on", ignoreCase = true) -> true
                args.size == 2 && args[1].equals("off", ignoreCase = true) -> false
                else -> {
                    sender.sendMessage(lang.msg("vote.broadcasts_usage"))
                    return true
                }
            }
            try {
                broadcasts.setBroadcasts(sender.uniqueId, enabled)
                sender.sendMessage(lang.msg(if (enabled) "vote.broadcasts_on" else "vote.broadcasts_off"))
            } catch (e: RuntimeException) {
                sender.server.logger.log(Level.WARNING, "Could not save vote broadcast preference", e)
                sender.sendMessage(lang.msg("vote.broadcasts_unavailable"))
            }
            return true
        }

        if (BedrockVoteForm.isBedrockPlayer(sender)) {
            bedrockForm.open(sender)
        } else {
            val message = voteCommand.execute(sender.name, sender.uniqueId)
            sender.sendMessage(message)
        }
        return true
    }
}
