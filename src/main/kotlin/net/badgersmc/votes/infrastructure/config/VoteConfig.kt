package net.badgersmc.votes.infrastructure.config

import net.badgersmc.votes.application.VoteSettings
import net.badgersmc.votes.application.VoteSite

data class StorageConfig(
    val backend: String = "sqlite",
    val file: String = "votes.db",
    val mariadb: MariaDbConfig = MariaDbConfig(),
)

data class MariaDbConfig(
    val host: String = "localhost",
    val port: Int = 3306,
    val database: String = "enthusiavotes",
    val user: String = "enthusia",
    val password: String = "changeme",
)

data class VoteConfig(
    override val minGold: Int = 1,
    override val maxGold: Int = 10,
    override val votePartyThreshold: Int = 100,
    override val votePartyDurationMinutes: Int = 5,
    val reminderIntervalMinutes: Int = 5,
    override val voteSound: String = "BLOCK_AMETHYST_BLOCK_CHIME",
    override val allSitesSound: String = "ENTITY_PLAYER_LEVELUP",
    override val allSitesBonusGold: Int = 20,
    override val allSitesBonusMultiplier: Double = 0.5,
    val enabledServices: List<String> = emptyList(),
    val storageConfig: StorageConfig = StorageConfig(),
    override val voteSites: List<VoteSite> = listOf(
        VoteSite("Minecraft-servers.gg", "https://minecraft-servers.gg/server/7920-play-enthusia-info/vote", "minecraft-servers.gg"),
        VoteSite("Minecraft.buzz", "https://minecraft.buzz/vote/enthusia", "Minecraft.Buzz"),
        VoteSite("Minecraft-ServerList.com", "https://minecraft-serverlist.com/server/5770/vote", "minecraft-serverlist-com"),
        VoteSite("MinecraftServers.org", "https://minecraftservers.org/vote/690289", "MinecraftServers.org"),
        VoteSite("Minecraft-server-list.com", "https://minecraft-server-list.com/server/521793/vote/", "MCSL"),
        VoteSite("Minecraft-MP", "https://minecraft-mp.com/server/366134/vote/", "Minecraft-MP.com"),
        VoteSite("MCServer-List.com", "https://mcserver-list.com/vote/67", "mcserver-list.com"),
        VoteSite("Top Minecraft Servers", "https://topminecraftservers.org/vote/44909", "TopMinecraftServers"),
        VoteSite("MinecraftServers.me", "https://minecraftservers.me/server/enthusia.smp.42542/vote", "MinecraftServers.me"),
        VoteSite("BestMCServerList", "https://bestmcserverlist.net/server/enthusia-net/vote", "BestMCServerList"),
        VoteSite("CraftVote", "https://craftvote.com/server/enthusia-smp/vote", "CraftVote"),
        VoteSite("MineList.net", "https://minelist.net/vote/5462", ""),
    ),
) : VoteSettings
