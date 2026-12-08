package net.badgersmc.votes.application

interface VoteSettings {
    val minGold: Int
    val maxGold: Int
    val votePartyThreshold: Int
    val votePartyDurationMinutes: Int
    val voteSound: String
    val allSitesSound: String
    val allSitesBonusGold: Int
    val allSitesBonusMultiplier: Double
    val voteSites: List<VoteSite>
}

data class VoteSite(
    val name: String,
    val url: String,
    val serviceName: String = "",
)
