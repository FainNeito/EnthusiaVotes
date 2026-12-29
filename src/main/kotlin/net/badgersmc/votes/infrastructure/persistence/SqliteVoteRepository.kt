package net.badgersmc.votes.infrastructure.persistence

import net.badgersmc.votes.application.VoteRepository
import net.badgersmc.votes.domain.MonthlyVoter
import net.badgersmc.votes.domain.PlayerStats
import net.badgersmc.votes.domain.VotePartyState
import net.badgersmc.votes.domain.VoteRecord
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.Instant
import java.util.UUID

class SqliteVoteRepository(
    private val databaseFactory: DatabaseFactory,
) : VoteRepository {

    private val db get() = databaseFactory.database

    override fun hasNameMcReward(uuid: UUID): Boolean = transaction(db) {
        !NameMcRewardTable.selectAll().where { NameMcRewardTable.playerUuid eq uuid.toString() }.empty()
    }

    override fun recordNameMcReward(uuid: UUID): Boolean = transaction(db) {
        NameMcRewardTable.insertIgnore { it[playerUuid] = uuid.toString() }.insertedCount == 1
    }

    override fun queueNameMcGold(uuid: UUID, addressKey: String, amount: Int): Boolean = transaction(db) {
        require(amount > 0)
        val playerId = uuid.toString()
        val verified = NameMcRewardTable.selectAll().where { NameMcRewardTable.playerUuid eq playerId }
        if (verified.empty()) return@transaction false
        NameMcGoldTable.insertIgnore {
            it[playerUuid] = playerId
            it[NameMcGoldTable.addressKey] = addressKey
            it[pendingGold] = amount
        }.insertedCount == 1
    }

    override fun takeNameMcGold(uuid: UUID): Int = transaction(db) {
        val playerId = uuid.toString()
        val pending = NameMcGoldTable.selectAll().where { NameMcGoldTable.playerUuid eq playerId }
            .singleOrNull()?.get(NameMcGoldTable.pendingGold) ?: return@transaction 0
        if (pending <= 0) return@transaction 0
        val taken = NameMcGoldTable.update({
            (NameMcGoldTable.playerUuid eq playerId) and (NameMcGoldTable.pendingGold eq pending)
        }) {
            it[pendingGold] = 0
        }
        if (taken == 1) pending else 0
    }

    override fun restoreNameMcGold(uuid: UUID, amount: Int) {
        require(amount > 0)
        transaction(db) {
            check(NameMcGoldTable.update({
                (NameMcGoldTable.playerUuid eq uuid.toString()) and (NameMcGoldTable.pendingGold eq 0)
            }) {
                it[pendingGold] = amount
            } == 1) { "NameMC gold reservation could not be restored for $uuid" }
        }
    }

    override fun saveVote(record: VoteRecord) {
        transaction(db) {
            SchemaUtils.create(VoteTable, PlayerStatsTable, OfflineVoteTable)

            VoteTable.insert {
                it[playerUuid] = record.playerUuid.toString()
                it[playerName] = record.playerName
                it[serviceName] = record.serviceName
                it[timestamp] = record.timestamp.epochSecond
                it[goldAwarded] = record.goldAwarded
            }

            val existing = PlayerStatsTable.selectAll()
                .where { PlayerStatsTable.playerUuid eq record.playerUuid.toString() }
                .singleOrNull()

            if (existing != null) {
                val newStreak = computeNewStreak(record.playerUuid, record.timestamp)
                PlayerStatsTable.update({ PlayerStatsTable.playerUuid eq record.playerUuid.toString() }) {
                    it[totalVotes] = existing[PlayerStatsTable.totalVotes] + 1
                    it[currentStreak] = newStreak
                    it[bestStreak] = maxOf(existing[PlayerStatsTable.bestStreak], newStreak)
                    it[lastVoteAt] = record.timestamp.epochSecond
                }
            } else {
                PlayerStatsTable.insert {
                    it[playerUuid] = record.playerUuid.toString()
                    it[totalVotes] = 1
                    it[currentStreak] = 1
                    it[bestStreak] = 1
                    it[lastVoteAt] = record.timestamp.epochSecond
                }
            }
        }
    }

    override fun getStats(uuid: UUID): PlayerStats = transaction(db) {
        val row = PlayerStatsTable.selectAll()
            .where { PlayerStatsTable.playerUuid eq uuid.toString() }
            .singleOrNull()
        row?.let { toPlayerStats(it) } ?: PlayerStats(playerUuid = uuid)
    }

    override fun getTotalVotes(uuid: UUID): Int = transaction(db) {
        VoteTable.selectAll()
            .where { VoteTable.playerUuid eq uuid.toString() }
            .count().toInt()
    }

    override fun getTopVoters(limit: Int): List<PlayerStats> = transaction(db) {
        PlayerStatsTable.selectAll()
            .orderBy(PlayerStatsTable.totalVotes, SortOrder.DESC)
            .limit(limit)
            .map { toPlayerStats(it) }
    }

    override fun getMonthlyVoters(start: Instant, end: Instant, limit: Int): List<MonthlyVoter> = transaction(db) {
        val count = VoteTable.id.count()
        val firstVote = VoteTable.timestamp.min()
        val lastId = VoteTable.id.max()
        VoteTable.select(VoteTable.playerUuid, count, firstVote, lastId)
            .where { (VoteTable.timestamp greaterEq start.epochSecond) and (VoteTable.timestamp less end.epochSecond) }
            .groupBy(VoteTable.playerUuid)
            .orderBy(count to SortOrder.DESC, firstVote to SortOrder.ASC, VoteTable.playerUuid to SortOrder.ASC)
            .limit(limit)
            .toList()
            .map { row ->
                val name = VoteTable.select(VoteTable.playerName)
                    .where { VoteTable.id eq requireNotNull(row[lastId]) }
                    .single()[VoteTable.playerName]
                MonthlyVoter(name, row[count])
            }
    }

    override fun getFirstVoteAt(): Instant? = transaction(db) {
        val first = VoteTable.timestamp.min()
        VoteTable.select(first).where { VoteTable.timestamp greater 0L }
            .single()[first]?.let(Instant::ofEpochSecond)
    }

    override fun getLatestVoterName(uuid: UUID): String? = transaction(db) {
        VoteTable.select(VoteTable.playerName)
            .where { VoteTable.playerUuid eq uuid.toString() }
            .orderBy(VoteTable.id, SortOrder.DESC)
            .limit(1)
            .singleOrNull()?.get(VoteTable.playerName)
    }

    override fun getMutedVoteBroadcasts(): Set<UUID> = transaction(db) {
        MutedVoteBroadcastTable.selectAll().map { UUID.fromString(it[MutedVoteBroadcastTable.playerUuid]) }.toSet()
    }

    override fun setVoteBroadcasts(uuid: UUID, enabled: Boolean) {
        transaction(db) {
            if (enabled) {
                MutedVoteBroadcastTable.deleteWhere { playerUuid eq uuid.toString() }
            } else {
                MutedVoteBroadcastTable.insertIgnore { it[playerUuid] = uuid.toString() }
            }
        }
    }

    override fun getTotalServerVotes(): Int = transaction(db) {
        VoteTable.selectAll().count().toInt()
    }

    override fun activateMultiplier(uuid: UUID): PlayerStats = transaction(db) {
        val now = System.currentTimeMillis()
        val existing = PlayerStatsTable.selectAll()
            .where { PlayerStatsTable.playerUuid eq uuid.toString() }
            .singleOrNull()
        if (existing != null) {
            PlayerStatsTable.update({ PlayerStatsTable.playerUuid eq uuid.toString() }) {
                it[multiplierActivatedAt] = now
            }
        } else {
            PlayerStatsTable.insert {
                it[playerUuid] = uuid.toString()
                it[totalVotes] = 0
                it[currentStreak] = 0
                it[bestStreak] = 0
                it[multiplierActivatedAt] = now
            }
        }
        getStats(uuid)
    }

    override fun getTodaysServices(uuid: UUID): Set<String> = transaction(db) {
        val todayStart = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond()
        VoteTable.selectAll()
            .where { (VoteTable.playerUuid eq uuid.toString()) and (VoteTable.timestamp greaterEq todayStart) }
            .map { it[VoteTable.serviceName] }
            .toSet()
    }

    private fun toPlayerStats(row: ResultRow): PlayerStats = PlayerStats(
        playerUuid = UUID.fromString(row[PlayerStatsTable.playerUuid]),
        totalVotes = row[PlayerStatsTable.totalVotes],
        currentStreak = row[PlayerStatsTable.currentStreak],
        bestStreak = row[PlayerStatsTable.bestStreak],
        lastVoteAt = row[PlayerStatsTable.lastVoteAt]?.let {
            Instant.ofEpochSecond(it)
        },
        multiplierActivatedAt = row[PlayerStatsTable.multiplierActivatedAt],
    )

    private fun computeNewStreak(uuid: UUID, now: Instant): Int {
        val existing = getStats(uuid)
        val last = existing.lastVoteAt ?: return 1

        val lastDate = java.time.LocalDate.ofInstant(last, java.time.ZoneId.systemDefault())
        val nowDate = java.time.LocalDate.ofInstant(now, java.time.ZoneId.systemDefault())

        return when {
            // Already voted today — same streak, don't increment
            lastDate == nowDate -> existing.currentStreak
            // Voted yesterday — streak continues
            lastDate.plusDays(1) == nowDate -> existing.currentStreak + 1
            // Missed a day — streak resets
            else -> 1
        }
    }

    override fun queueOfflineGold(uuid: UUID, gold: Int) {
        transaction(db) {
            val existing = OfflineVoteTable.selectAll()
                .where { OfflineVoteTable.playerUuid eq uuid.toString() }
                .singleOrNull()
            if (existing != null) {
                OfflineVoteTable.update({ OfflineVoteTable.playerUuid eq uuid.toString() }) {
                    it[this.gold] = existing[OfflineVoteTable.gold] + gold
                    it[createdAt] = System.currentTimeMillis()
                }
            } else {
                OfflineVoteTable.insert {
                    it[playerUuid] = uuid.toString()
                    it[this.gold] = gold
                    it[createdAt] = System.currentTimeMillis()
                }
            }
        }
    }

    override fun getPendingOfflineGold(uuid: UUID): Int? = transaction(db) {
        OfflineVoteTable.selectAll()
            .where { OfflineVoteTable.playerUuid eq uuid.toString() }
            .singleOrNull()
            ?.get(OfflineVoteTable.gold)
    }

    override fun clearOfflineGold(uuid: UUID) {
        transaction(db) {
            OfflineVoteTable.deleteWhere { OfflineVoteTable.playerUuid eq uuid.toString() }
        }
    }

    override fun getAllSitesCompletedAt(uuid: UUID): Long = transaction(db) {
        AllSitesBonusTable.selectAll()
            .where { AllSitesBonusTable.playerUuid eq uuid.toString() }
            .singleOrNull()
            ?.get(AllSitesBonusTable.completedAt) ?: 0L
    }

    override fun recordAllSitesCompletion(uuid: UUID, completedAt: Long) {
        transaction(db) {
            val updated = AllSitesBonusTable.update({ AllSitesBonusTable.playerUuid eq uuid.toString() }) {
                it[AllSitesBonusTable.completedAt] = completedAt
            }
            if (updated == 0) {
                AllSitesBonusTable.insert {
                    it[playerUuid] = uuid.toString()
                    it[AllSitesBonusTable.completedAt] = completedAt
                }
            }
        }
    }

    override fun savePartyState(state: VotePartyState) {
        transaction(db) {
            VotePartyTable.deleteAll()
            VotePartyTable.insert {
                it[active] = state.active
                it[currentVotes] = state.currentVotes
                it[threshold] = state.threshold
                it[startedAt] = state.startedAt?.epochSecond
            }
        }
    }

    override fun loadPartyState(): VotePartyState? = transaction(db) {
        SchemaUtils.create(VoteTable, PlayerStatsTable, VotePartyTable)
        VotePartyTable.selectAll().singleOrNull()?.let { row ->
            VotePartyState(
                active = row[VotePartyTable.active],
                currentVotes = row[VotePartyTable.currentVotes],
                threshold = row[VotePartyTable.threshold],
                justActivated = false,
                startedAt = row[VotePartyTable.startedAt]?.let { Instant.ofEpochSecond(it) },
            )
        }
    }
}
