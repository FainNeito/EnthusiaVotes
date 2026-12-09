package architecture

import net.badgersmc.votes.application.NameMcReward
import net.badgersmc.votes.infrastructure.bukkit.VoteItemFactory
import net.badgersmc.votes.infrastructure.namemc.NameMcAddressKey
import net.badgersmc.votes.infrastructure.persistence.LocalDatabaseFactory
import net.badgersmc.votes.infrastructure.persistence.Migrations
import net.badgersmc.votes.infrastructure.persistence.SqliteVoteRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.net.InetAddress
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NameMcRewardTest {
    @TempDir
    lateinit var storage: Path

    @Test
    fun `configured gold reward is split into full stacks and a remainder`() {
        assertEquals(List(31) { 64 } + 16, VoteItemFactory.goldStackSizes(2000).toList())
        assertEquals(listOf(10), VoteItemFactory.goldStackSizes(10).toList())
        assertEquals(emptyList(), VoteItemFactory.goldStackSizes(0).toList())
    }

    @Test
    fun `two simultaneous claims on one address reserve exactly one payout`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repository = SqliteVoteRepository(factory)
        val address = InetAddress.getByName("192.0.2.1")
        val key = NameMcAddressKey(factory).forAddress(address)
        val reopenedKey = NameMcAddressKey(LocalDatabaseFactory(storage.toFile(), "votes.db"))
        assertEquals(key, reopenedKey.forAddress(address))
        assertNotEquals(key, reopenedKey.forAddress(InetAddress.getByName("192.0.2.2")))
        val profiles = List(2) { UUID.randomUUID().also { repository.recordNameMcReward(it) } }
        val start = CountDownLatch(1)
        Executors.newFixedThreadPool(2).use { pool ->
            val results = profiles.map { profile ->
                pool.submit<Boolean> {
                    start.await()
                    repository.queueNameMcGold(profile, key, 16)
                }
            }
            start.countDown()
            assertEquals(1, results.count { it.get(10, TimeUnit.SECONDS) })
        }
        assertEquals(listOf(0, 16), profiles.map(repository::takeNameMcGold).sorted())
    }

    @Test
    fun `gold is queued once per address and profile without blocking the tag`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repository = SqliteVoteRepository(factory)
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        val third = UUID.randomUUID()
        val sharedAddress = "a".repeat(64)
        val otherAddress = "b".repeat(64)
        val liked = NameMcReward(repository) { true }

        assertFalse(repository.queueNameMcGold(first, sharedAddress, 16))
        assertEquals(NameMcReward.Result.UNLOCKED, liked.verify(first))
        assertEquals(NameMcReward.Result.UNLOCKED, liked.verify(second))
        assertEquals(NameMcReward.Result.UNLOCKED, liked.verify(third))
        assertTrue(repository.queueNameMcGold(first, sharedAddress, 16))
        assertFalse(repository.queueNameMcGold(second, sharedAddress, 16))
        assertFalse(repository.queueNameMcGold(first, otherAddress, 16))
        assertTrue(repository.queueNameMcGold(third, otherAddress, 16))

        val reopened = SqliteVoteRepository(LocalDatabaseFactory(storage.toFile(), "votes.db"))
        assertEquals(16, reopened.takeNameMcGold(first))
        assertEquals(0, reopened.takeNameMcGold(first))
        assertEquals(0, reopened.takeNameMcGold(second))
        assertEquals(16, reopened.takeNameMcGold(third))
        assertFalse(reopened.queueNameMcGold(second, sharedAddress, 16))
        assertTrue(reopened.hasNameMcReward(second))
        assertEquals(0, reopened.getTotalServerVotes())
    }

    @Test
    fun `only verified likes unlock a durable cosmetic without recording votes`() {
        val factory = LocalDatabaseFactory(storage.toFile(), "votes.db")
        Migrations.run(factory.database)
        val repository = SqliteVoteRepository(factory)
        val player = UUID.randomUUID()
        val liked = NameMcReward(repository) { true }

        assertEquals(NameMcReward.Result.NOT_LIKED, NameMcReward(repository) { false }.verify(player))
        assertEquals(NameMcReward.Result.UNAVAILABLE, NameMcReward(repository) { throw IOException() }.verify(player))
        assertFalse(repository.hasNameMcReward(player))
        assertEquals(NameMcReward.Result.UNLOCKED, liked.verify(player))
        val reopened = SqliteVoteRepository(LocalDatabaseFactory(storage.toFile(), "votes.db"))
        assertTrue(reopened.hasNameMcReward(player))
        assertFalse(reopened.recordNameMcReward(player))
        assertEquals(NameMcReward.Result.ALREADY_UNLOCKED, NameMcReward(reopened) { error("No second lookup") }.verify(player))
        assertEquals(0, reopened.getTotalServerVotes())
    }
}
