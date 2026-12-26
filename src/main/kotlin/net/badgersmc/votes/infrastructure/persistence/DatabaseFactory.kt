package net.badgersmc.votes.infrastructure.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import net.badgersmc.votes.infrastructure.config.MariaDbConfig
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.transactions.transaction
import java.io.File
import javax.sql.DataSource

interface DatabaseFactory {
    val database: Database
    fun close()
}

class LocalDatabaseFactory(
    private val dataFolder: File,
    private val fileName: String,
) : DatabaseFactory {
    override val database: Database by lazy {
        dataFolder.mkdirs()
        val url = "jdbc:sqlite:${dataFolder.absolutePath}/$fileName"
        Database.connect(url, "org.sqlite.JDBC")
    }

    override fun close() {
        // SQLite auto-closes on JVM exit
    }
}

class RemoteDatabaseFactory(
    private val config: MariaDbConfig,
) : DatabaseFactory {
    private val dataSource: DataSource by lazy { createDataSource() }

    override val database: Database by lazy {
        Database.connect(dataSource)
    }

    private fun createDataSource(): HikariDataSource {
        val hikariConfig = HikariConfig().apply {
            jdbcUrl = "jdbc:mariadb://${config.host}:${config.port}/${config.database}?useSSL=false"
            username = config.user
            password = config.password
            driverClassName = "org.mariadb.jdbc.Driver"
            maximumPoolSize = 10
            minimumIdle = 2
            idleTimeout = 30_000
            maxLifetime = 600_000
            connectionTimeout = 5_000
            isAutoCommit = false
        }
        return HikariDataSource(hikariConfig)
    }

    override fun close() {
        (dataSource as? HikariDataSource)?.close()
    }
}

object VoteTable : Table("votes") {
    val id = long("id").autoIncrement()
    val playerUuid = text("player_uuid")
    val playerName = text("player_name")
    val serviceName = text("service_name")
    val timestamp = long("timestamp")
    val goldAwarded = integer("gold_awarded").default(0)

    override val primaryKey = PrimaryKey(id)
}

object PlayerStatsTable : Table("player_stats") {
    val playerUuid = text("player_uuid")
    val totalVotes = integer("total_votes").default(0)
    val currentStreak = integer("current_streak").default(0)
    val bestStreak = integer("best_streak").default(0)
    val lastVoteAt = long("last_vote_at").nullable()
    val multiplierActivatedAt = long("multiplier_activated_at").default(0)

    override val primaryKey = PrimaryKey(playerUuid)
}

object OfflineVoteTable : Table("offline_votes") {
    val playerUuid = text("player_uuid")
    val gold = integer("gold")
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(playerUuid)
}

object AllSitesBonusTable : Table("all_sites_bonus") {
    val playerUuid = varchar("player_uuid", 36)
    val completedAt = long("completed_at")
    override val primaryKey = PrimaryKey(playerUuid)
}

object VotePartyTable : Table("vote_party") {
    val active = bool("active")
    val currentVotes = integer("current_votes")
    val threshold = integer("threshold")
    val startedAt = long("started_at").nullable()
}

object NameMcRewardTable : Table("namemc_rewards") {
    val playerUuid = varchar("player_uuid", 36)
    override val primaryKey = PrimaryKey(playerUuid)
}

object NameMcGoldTable : Table("namemc_gold") {
    val playerUuid = varchar("player_uuid", 36)
    val addressKey = varchar("address_key", 64).uniqueIndex()
    val pendingGold = integer("pending_gold")
    override val primaryKey = PrimaryKey(playerUuid)
}

object NameMcAddressSecretTable : Table("namemc_address_secret") {
    val id = integer("id")
    val secret = varchar("secret", 64)
    override val primaryKey = PrimaryKey(id)
}

object MutedVoteBroadcastTable : Table("muted_vote_broadcasts") {
    val playerUuid = varchar("player_uuid", 36)
    override val primaryKey = PrimaryKey(playerUuid)
}

object Migrations {
    fun run(database: Database) {
        transaction(database) {
            // Use create (IF NOT EXISTS) instead of createMissingTablesAndColumns —
            // SQLite doesn't support ALTER TABLE MODIFY COLUMN, so schema migration
            // must be done manually (or delete votes.db for a clean slate).
            SchemaUtils.create(
                VoteTable, PlayerStatsTable, OfflineVoteTable, VotePartyTable,
                NameMcRewardTable, NameMcGoldTable, NameMcAddressSecretTable,
                MutedVoteBroadcastTable, AllSitesBonusTable,
            )

            // Manual column additions for upgrades (SQLite doesn't support MODIFY COLUMN).
            // Only add if the column doesn't already exist — don't silently swallow errors.
            val existingColumns = exec("PRAGMA table_info(player_stats)") { rs ->
                buildSet { while (rs.next()) add(rs.getString("name").lowercase()) }
            } ?: emptySet()
            if ("multiplier_activated_at" !in existingColumns) {
                exec("ALTER TABLE player_stats ADD COLUMN multiplier_activated_at INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
