package net.badgersmc.votes.infrastructure.bukkit

import com.google.common.cache.CacheBuilder
import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.NameMcReward
import net.badgersmc.votes.application.VoteRepository
import net.badgersmc.votes.infrastructure.namemc.NameMcAddressKey
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.logging.Level

class NameMcRewardCommand(
    private val reward: NameMcReward,
    private val repository: VoteRepository,
    private val addressKey: NameMcAddressKey,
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
        val address = sender.address?.address
        val gold = plugin.config.getInt("namemc.raw-gold", 2000).coerceAtLeast(0)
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
            val goldMessage = if (gold > 0 &&
                (result == NameMcReward.Result.UNLOCKED || result == NameMcReward.Result.ALREADY_UNLOCKED)
            ) {
                try {
                    when {
                        address == null -> "namemc.gold_unavailable"
                        repository.queueNameMcGold(playerId, addressKey.forAddress(address), gold) -> null
                        else -> "namemc.gold_already_claimed"
                    }
                } catch (e: RuntimeException) {
                    plugin.logger.log(Level.WARNING, "Could not reserve NameMC gold", e)
                    "namemc.gold_unavailable"
                }
            } else null
            scheduler.runTask(plugin, Runnable {
                val player = plugin.server.getPlayer(playerId) ?: return@Runnable
                player.sendMessage(lang.msg(key))
                if (!deliverNameMcGold(player, repository, lang) && goldMessage != null) {
                    player.sendMessage(lang.msg(goldMessage))
                }
            })
        })
        return true
    }
}

internal fun deliverNameMcGold(
    player: Player,
    repository: VoteRepository,
    lang: LangService,
): Boolean {
    val gold = try {
        repository.takeNameMcGold(player.uniqueId)
    } catch (e: RuntimeException) {
        player.server.logger.log(Level.WARNING, "Could not retrieve pending NameMC gold", e)
        player.sendMessage(lang.msg("namemc.gold_unavailable"))
        return true
    }
    if (gold <= 0) return false
    VoteItemFactory.giveGold(player, gold)
    player.sendMessage(lang.msg("namemc.gold_received", "amount" to gold.toString()))
    return true
}
