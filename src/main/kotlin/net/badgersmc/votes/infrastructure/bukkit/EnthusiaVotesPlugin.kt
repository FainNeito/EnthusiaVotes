package net.badgersmc.votes.infrastructure.bukkit

import net.badgersmc.votes.application.WebsiteVoteStandings
import net.badgersmc.votes.infrastructure.config.MariaDbConfig
import net.badgersmc.votes.infrastructure.config.StorageConfig
import net.badgersmc.votes.infrastructure.di.ServiceModule
import net.badgersmc.votes.infrastructure.persistence.DatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.LocalDatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.Migrations
import net.badgersmc.votes.infrastructure.persistence.RemoteDatabaseFactory
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginEnableEvent
import org.bukkit.plugin.java.JavaPlugin
import java.time.Instant

class EnthusiaVotesPlugin : JavaPlugin() {

    internal var databaseFactory: DatabaseFactory? = null

    lateinit var services: ServiceModule
        private set

    internal var proxiedDeliveryService: ProxiedDeliveryService? = null
        private set
    private var placeholdersRegistered = false
    private val websiteStandings by lazy { WebsiteVoteStandings(services.voteRepository) }

    override fun onEnable() {
        saveDefaultConfig()

        val storageConfig = loadStorageConfig()
        databaseFactory = createDatabaseFactory(storageConfig)
        Migrations.run(databaseFactory!!.database)

        services = ServiceModule(this)

        // Register proxy plugin messaging channels
        val proxiedDelivery = ProxiedDeliveryService(this)
        proxiedDelivery.register()
        proxiedDeliveryService = proxiedDelivery

        server.commandMap.register(
            "vote",
            VoteBukkitCommand(services.voteCommand, services.bedrockVoteForm, services.lang, services.voteBroadcaster),
        )

        server.commandMap.register(
            "votesites",
            VoteSitesBukkitCommand(services.voteSitesCommand, services.lang),
        )

        server.commandMap.register(
            "evadmin",
            EVAdminBukkitCommand(services.evAdminCommand, services.lang, dataFolder.resolve("lang/en_US.yml")),
        )

        server.commandMap.register(
            "votetop",
            VoteTopBukkitCommand(services.voteTopCommand, this, services.voteBroadcaster),
        )

        server.pluginManager.registerEvents(services.voteListener, this)
        server.commandMap.register(
            "enthusiavotes",
            NameMcRewardCommand(
                services.nameMcReward, services.voteRepository, services.nameMcAddressKey,
                this, services.lang, services.voteBroadcaster,
            ),
        )
        server.pluginManager.registerEvents(services.miningListener, this)
        server.pluginManager.registerEvents(services.offlineVoteLoginListener, this)

        // STARTUP plugins can enable before PlaceholderAPI even with an explicit dependency.
        server.pluginManager.registerEvents(object : Listener {
            @EventHandler
            fun onPluginEnable(event: PluginEnableEvent) {
                if (event.plugin.name == "PlaceholderAPI") registerPlaceholders()
            }
        }, this)
        if (server.pluginManager.isPluginEnabled("PlaceholderAPI")) {
            registerPlaceholders()
        }

        services.scheduler.start()

        // Resume active VoteParty from DB if server restarted mid-party
        services.resumeGiveawaysOnStartup()

        logger.info("EnthusiaVotes enabled.")
    }

    override fun onDisable() {
        if (::services.isInitialized) {
            services.scheduler.stop()
            services.nexusScheduler.cancelAll()
            if (placeholdersRegistered && services.placeholderExpansion.isRegistered()) {
                services.placeholderExpansion.unregister()
            }
            placeholdersRegistered = false
        }
        proxiedDeliveryService?.unregister()
        proxiedDeliveryService = null
        databaseFactory?.close()
        databaseFactory = null
    }

    /**
     * Called by MaceGuard's website export through reflection, off the server thread.
     * Returns `month`, `items` and `history` with public names and vote counts only.
     */
    fun websiteMonthlyVotes(nowMillis: Long): Map<String, Any> = websiteStandings.at(Instant.ofEpochMilli(nowMillis))

    private fun registerPlaceholders() {
        if (placeholdersRegistered) return
        placeholdersRegistered = services.placeholderExpansion.register()
        if (placeholdersRegistered) {
            logger.info("PlaceholderAPI expansion registered.")
        } else {
            logger.warning("Could not register the EnthusiaVotes PlaceholderAPI expansion.")
        }
    }

    private fun loadStorageConfig(): StorageConfig {
        val backend = config.getString("storage.backend") ?: "sqlite"
        val file = config.getString("storage.file") ?: "votes.db"
        val mariadb = config.getConfigurationSection("storage.mariadb")
        val mariadbConfig = if (mariadb != null) {
            MariaDbConfig(
                host = mariadb.getString("host", "localhost") ?: "localhost",
                port = mariadb.getInt("port", 3306),
                database = mariadb.getString("database", "enthusiavotes") ?: "enthusiavotes",
                user = mariadb.getString("user", "enthusia") ?: "enthusia",
                password = mariadb.getString("password", "changeme") ?: "changeme",
            )
        } else {
            MariaDbConfig()
        }
        return StorageConfig(
            backend = backend,
            file = file,
            mariadb = mariadbConfig,
        )
    }

    private fun createDatabaseFactory(storageConfig: StorageConfig): DatabaseFactory {
        return when (storageConfig.backend.lowercase()) {
            "mariadb" -> RemoteDatabaseFactory(storageConfig.mariadb)
            else -> LocalDatabaseFactory(dataFolder, storageConfig.file)
        }
    }
}
