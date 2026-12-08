package net.badgersmc.votes.infrastructure.config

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

data class VoteSite(
    val name: String,
    val url: String,
    val serviceName: String = "",
)

data class VoteConfig(
    val minGold: Int = 1,
    val maxGold: Int = 10,
    val votePartyThreshold: Int = 100,
    val votePartyDurationMinutes: Int = 5,
    val reminderIntervalMinutes: Int = 5,
    val voteSound: String = "BLOCK_AMETHYST_BLOCK_CHIME",
    val allSitesSound: String = "ENTITY_PLAYER_LEVELUP",
    val allSitesBonusGold: Int = 20,
    val allSitesBonusMultiplier: Double = 0.5,
    val enabledServices: List<String> = emptyList(),
    val storageConfig: StorageConfig = StorageConfig(),
    val voteSites: List<VoteSite> = listOf(
        VoteSite("MinecraftServers.org", "https://minecraftservers.org/vote/690289", "MinecraftServers.org"),
        VoteSite("Minecraft-MP", "https://minecraft-mp.com/server/366134/vote/", "Minecraft-MP.com"),
        VoteSite("MCServer-List.com", "https://mcserver-list.com/vote/67", "mcserver-list.com"),
        VoteSite("Top Minecraft Servers", "https://topminecraftservers.org/vote/44909", "TopMinecraftServers"),
        VoteSite("MinecraftServers.me", "https://minecraftservers.me/server/enthusia.smp.42542/vote", "MinecraftServers.me"),
        VoteSite("BestMCServerList", "https://bestmcserverlist.net/server/enthusia-net/vote", "BestMCServerList"),
        VoteSite("CraftVote", "https://craftvote.com/server/enthusia-smp/vote", "CraftVote"),
        VoteSite("Minecraft-Servers.gg", "https://minecraft-servers.gg/server/8228-enthusia-net/vote"),
        VoteSite("MineList.net", "https://minelist.net/vote/5462"),
    ),
)
