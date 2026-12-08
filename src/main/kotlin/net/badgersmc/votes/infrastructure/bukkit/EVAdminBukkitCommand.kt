package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.EVAdminCommand
import net.kyori.adventure.text.Component
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.configuration.file.YamlConfiguration
import java.io.File

class EVAdminBukkitCommand(
    private val evAdminCommand: EVAdminCommand,
    private val lang: LangService,
    private val localeFile: File,
) : Command("evadmin") {
    init {
        permission = "enthusiavotes.admin"
    }

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (!testPermission(sender)) return true

        if (args.size == 1 && args[0].equals("reload", ignoreCase = true)) {
            try {
                // Nexus falls back on YAML errors. Validate first to keep the active messages.
                if (localeFile.exists()) {
                    localeFile.reader(Charsets.UTF_8).use { YamlConfiguration().load(it) }
                }
                lang.reload()
                sender.sendMessage(Component.text("EnthusiaVotes messages reloaded."))
            } catch (_: Exception) {
                sender.sendMessage(Component.text("Could not reload EnthusiaVotes messages. Check lang/en_US.yml."))
            }
        } else {
            sender.sendMessage(evAdminCommand.execute(args.toList()))
        }
        return true
    }
}
