package net.badgersmc.votes.application

import net.badgersmc.nexus.i18n.LangService
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import java.util.UUID

class VoteCommand(
    private val voteRepository: VoteRepository,
    private val voteConfig: VoteSettings,
    private val lang: LangService,
    private val rewardService: RewardService,
) {
    fun execute(playerName: String, playerUuid: UUID): Component {
        val stats = voteRepository.getStats(playerUuid)
        val todaysServices = voteRepository.getTodaysServices(playerUuid)
        val total = stats.totalVotes.toString()
        val streak = stats.currentStreak.toString()
        val best = stats.bestStreak.toString()
        val multiplier = rewardService.getMiningMultiplier(playerUuid)
        val multiplierStr = multiplier.toString()

        val lines = mutableListOf(
            lang.msg("vote.stats.header", "player" to playerName),
            lang.msg("vote.stats.total", "total" to total),
            lang.msg("vote.stats.streak", "streak" to streak),
            lang.msg("vote.stats.best", "best" to best),
            lang.msg("vote.stats.multiplier", "multiplier" to multiplierStr),
            lang.msg("vote.stats.empty_separator"),
            lang.msg("vote.stats.site_header"),
        )

        for (site in voteConfig.voteSites) {
            if (site.serviceName.isBlank()) {
                lines.add(lang.msg("vote.stats.site_entry_untracked", "name" to site.name, "url" to site.url))
            } else if (site.serviceName in todaysServices) {
                lines.add(lang.msg("vote.stats.site_entry_voted", "name" to site.name))
            } else {
                lines.add(lang.msg("vote.stats.site_entry_unvoted", "name" to site.name, "url" to site.url))
            }
        }

        lines.add(lang.msg("namemc.vote_link"))
        lines.add(lang.msg("vote.broadcasts_link"))
        return Component.join(JoinConfiguration.separator(Component.newline()), lines)
    }
}
