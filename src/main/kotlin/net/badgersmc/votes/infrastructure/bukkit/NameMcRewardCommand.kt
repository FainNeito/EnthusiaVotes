package net.badgersmc.votes.infrastructure.bukkit

import com.google.common.cache.CacheBuilder
import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.NameMcReward
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.logging.Level

class NameMcRewardCommand(
    private val reward: NameMcReward,
    private val plugin: JavaPlugin,
    private val lang: LangService,
) : Command("namemc") {
    private val checks = CacheBuilder.newBuilder().expireAfterWrite(15, TimeUnit.SECONDS)
        .maximumSize(10_000).build<UUID, Boolean>().asMap()

    init {
        permission = "enthusiavotes.vote"
    }

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (!testPermission(sender)) return true
        if (sender !is Player) {
            sender.sendMessage(lang.msg("error.players_only"))
            return true
        }
        if (!args.singleOrNull().equals("claim", ignoreCase = true)) {
            sender.sendMessage(lang.msg("namemc.help"))
            return true
        }

        val playerId = sender.uniqueId
        if (checks.putIfAbsent(playerId, true) != null) {
            sender.sendMessage(lang.msg("namemc.cooldown"))
            return true
        }
        val scheduler = plugin.server.scheduler
        scheduler.runTaskAsynchronously(plugin, Runnable {
            val result = try {
                reward.verify(playerId)
            } catch (e: RuntimeException) {
                plugin.logger.log(Level.WARNING, "Could not check NameMC reward", e)
                NameMcReward.Result.UNAVAILABLE
            }
            val key = when (result) {
                NameMcReward.Result.UNLOCKED -> "namemc.unlocked"
                NameMcReward.Result.ALREADY_UNLOCKED -> "namemc.already_unlocked"
                NameMcReward.Result.NOT_LIKED -> "namemc.help"
                NameMcReward.Result.UNAVAILABLE -> "namemc.unavailable"
            }
            scheduler.runTask(plugin, Runnable { plugin.server.getPlayer(playerId)?.sendMessage(lang.msg(key)) })
        })
        return true
    }
}
