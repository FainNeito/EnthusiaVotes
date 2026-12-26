package architecture

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import net.badgersmc.nexus.i18n.LangService
import net.badgersmc.votes.application.GoldDelivery
import net.badgersmc.votes.application.RewardService
import net.badgersmc.votes.application.VoteBroadcaster
import net.badgersmc.votes.application.VotePartyService
import net.badgersmc.votes.application.VoteService
import net.badgersmc.votes.application.VoteSite
import net.badgersmc.votes.infrastructure.bukkit.OfflineVoteLoginListener
import net.badgersmc.votes.infrastructure.config.VoteConfig
import net.badgersmc.votes.infrastructure.persistence.LocalDatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.Migrations
import net.badgersmc.votes.infrastructure.persistence.SqliteVoteRepository
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.player.PlayerJoinEvent
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.UUID
import kotlin.test.assertEquals

class AllSitesBonusTest {
    @TempDir
    lateinit var storage: Path

    private val profile = UUID.randomUUID()
    private val lang = mockk<LangService>(relaxed = true)
    private val delivery = mockk<GoldDelivery>(relaxed = true)
    private val broadcaster = mockk<VoteBroadcaster>(relaxed = true)
    private val config = VoteConfig(
        minGold = 1,
        maxGold = 1,
        allSitesBonusGold = 20,
        allSitesBonusMultiplier = 0.5,
        voteSites = listOf(
            VoteSite("One", "https://one.example", "one"),
            VoteSite("Two", "https://two.example", "two"),
            VoteSite("Link only", "https://link.example", ""),
        ),
    )
    private lateinit var repository: SqliteVoteRepository
    private lateinit var rewards: RewardService
    private lateinit var service: VoteService

    @BeforeEach
    fun setUp() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        repository = SqliteVoteRepository(factory)
        val party = VotePartyService(config, { _, _ -> }, repository)
        rewards = RewardService(repository, party, lang, config)
        service = VoteService(repository, rewards, broadcaster, delivery, party, config, lang)
        mockkStatic(Bukkit::class)
        every { Bukkit.getPlayer(profile) } returns null
    }

    @AfterEach
    fun tearDown() = unmockkStatic(Bukkit::class)

    private fun vote(serviceName: String) = service.processVote("Voter", profile, serviceName)

    @Test
    fun `an offline voter is queued the all-sites gold once`() {
        assertEquals(1, vote("one").gold)
        assertEquals(21, vote("two").gold)
        assertEquals(1, vote("two").gold)
        assertEquals(1, vote("unlisted").gold)

        assertEquals(24, repository.getPendingOfflineGold(profile))
        verify(exactly = 0) { delivery.deliver(any(), any()) }
    }

    @Test
    fun `queued bonus gold is delivered at login once`() {
        vote("one")
        vote("two")
        val player = mockk<Player>(relaxed = true)
        every { player.uniqueId } returns profile
        val event = mockk<PlayerJoinEvent> { every { this@mockk.player } returns player }
        val listener = OfflineVoteLoginListener(repository, delivery, lang, broadcaster)

        listener.onPlayerJoin(event)
        listener.onPlayerJoin(event)

        verify(exactly = 1) { delivery.deliver(profile, 22) }
        assertEquals(null, repository.getPendingOfflineGold(profile))
    }

    @Test
    fun `completing all sites raises the mining multiplier even without a streak`() {
        assertEquals(1.0, vote("one").multiplier)
        assertEquals(1.5, vote("two").multiplier)
        assertEquals(1.5, rewards.getMiningMultiplier(profile))
    }

    @Test
    fun `the mining bonus expires after the multiplier duration`() {
        val expired = System.currentTimeMillis() - RewardService.MULTIPLIER_DURATION_MS - 1
        repository.recordAllSitesCompletion(profile, expired)

        assertEquals(1.0, rewards.getMiningMultiplier(profile))
    }

    @Test
    fun `a completion from an earlier day does not block today's bonus`() {
        repository.recordAllSitesCompletion(profile, System.currentTimeMillis() - 48 * 60 * 60 * 1000L)

        vote("one")

        assertEquals(21, vote("two").gold)
    }
}
