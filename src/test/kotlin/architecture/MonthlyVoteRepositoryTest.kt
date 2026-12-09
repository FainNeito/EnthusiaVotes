package architecture

import net.badgersmc.votes.domain.VoteRecord
import net.badgersmc.votes.infrastructure.persistence.LocalDatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.Migrations
import net.badgersmc.votes.infrastructure.persistence.SqliteVoteRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MonthlyVoteRepositoryTest {
    @TempDir
    lateinit var storage: Path

    @Test
    fun `latest recorded player name works for historical votes`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repo = SqliteVoteRepository(factory)
        val player = UUID.randomUUID()
        assertNull(repo.getLatestVoterName(player))
        repo.saveVote(VoteRecord(playerUuid = player, playerName = "OldName", serviceName = "site"))
        repo.saveVote(VoteRecord(playerUuid = player, playerName = ".NewName", serviceName = "site"))
        assertEquals(".NewName", repo.getLatestVoterName(player))
        assertEquals(2, repo.getTopVoters(10).single().totalVotes)
    }

    @Test
    fun `vote broadcasts default on and opt outs persist by UUID`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repo = SqliteVoteRepository(factory)
        val player = UUID.randomUUID()
        assertEquals(emptySet<UUID>(), repo.getMutedVoteBroadcasts())
        repo.setVoteBroadcasts(player, enabled = false)
        repo.setVoteBroadcasts(player, enabled = false)
        val reopened = SqliteVoteRepository(LocalDatabaseFactory(storage.toFile(), "votes.db"))
        assertEquals(setOf(player), reopened.getMutedVoteBroadcasts())
        reopened.setVoteBroadcasts(player, enabled = true)
        assertEquals(emptySet<UUID>(), repo.getMutedVoteBroadcasts())
    }

    @Test
    fun `month uses UTC boundaries and combines renamed voters by UUID`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repo = SqliteVoteRepository(factory)
        val start = Instant.parse("2026-12-01T00:00:00Z")
        val end = Instant.parse("2027-01-01T00:00:00Z")
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        fun vote(id: UUID, name: String, whenRecorded: Instant) {
            repo.saveVote(VoteRecord(playerUuid = id, playerName = name, serviceName = "site", timestamp = whenRecorded))
        }

        vote(first, "Outside", start.minusSeconds(1))
        vote(second, "Second", start.plusSeconds(1))
        vote(first, "OldName", start)
        vote(first, "NewName", start.plusSeconds(2))
        vote(second, "Second", start.plusSeconds(3))
        vote(first, "NextMonth", end)

        val standings = repo.getMonthlyVoters(start, end, 10)
        assertEquals(listOf("NewName", "Second"), standings.map { it.playerName })
        assertEquals(listOf(2L, 2L), standings.map { it.votes })
        assertEquals(standings.take(1), repo.getMonthlyVoters(start, end, 1))
        assertEquals(emptyList(), repo.getMonthlyVoters(end.plusSeconds(1), end.plusSeconds(2), 10))
    }
}
