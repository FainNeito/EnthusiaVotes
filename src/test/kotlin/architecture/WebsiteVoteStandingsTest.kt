package architecture

import net.badgersmc.votes.application.WebsiteVoteStandings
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

class WebsiteVoteStandingsTest {
    @TempDir
    lateinit var storage: Path

    private val repo by lazy {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        SqliteVoteRepository(factory)
    }

    private fun vote(id: UUID, name: String, at: String) =
        repo.saveVote(VoteRecord(playerUuid = id, playerName = name, serviceName = "site", timestamp = Instant.parse(at)))

    private fun row(name: String, votes: Long) = mapOf("name" to name, "votes" to votes)

    @Test
    fun `current month and earlier months with votes are listed newest first`() {
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        vote(first, "Early", "2026-09-30T23:59:59Z")
        vote(first, "Renamed", "2026-11-01T00:00:00Z")
        vote(second, "*Bedrock Player", "2026-12-01T00:00:00Z")
        vote(second, "*Bedrock Player", "2026-12-02T00:00:00Z")
        vote(first, "Renamed", "2026-12-03T00:00:00Z")

        val result = WebsiteVoteStandings(repo).at(Instant.parse("2026-12-29T07:00:00Z"))

        assertEquals("2026-12", result["month"])
        assertEquals(listOf(row("*Bedrock Player", 2), row("Renamed", 1)), result["items"])
        assertEquals(
            listOf(
                mapOf("month" to "2026-11", "items" to listOf(row("Renamed", 1))),
                mapOf("month" to "2026-09", "items" to listOf(row("Early", 1))),
            ),
            result["history"],
        )
    }

    @Test
    fun `new votes and a new month show up on the next read`() {
        val player = UUID.randomUUID()
        val standings = WebsiteVoteStandings(repo)
        assertEquals(emptyList<Any>(), standings.at(Instant.parse("2026-12-30T00:00:00Z"))["items"])
        vote(player, "Player", "2026-12-31T00:00:00Z")
        assertEquals(listOf(row("Player", 1)), standings.at(Instant.parse("2026-12-31T01:00:00Z"))["items"])

        val january = standings.at(Instant.parse("2027-01-01T00:00:00Z"))
        assertEquals("2027-01", january["month"])
        assertEquals(emptyList<Any>(), january["items"])
        assertEquals(listOf(mapOf("month" to "2026-12", "items" to listOf(row("Player", 1)))), january["history"])
    }

    @Test
    fun `names the website refuses keep their place without the name`() {
        vote(UUID.randomUUID(), "<b>bad</b>", "2026-12-01T00:00:00Z")
        val result = WebsiteVoteStandings(repo).at(Instant.parse("2026-12-29T07:00:00Z"))
        assertEquals(listOf(row("Unknown player", 1)), result["items"])
    }
}
