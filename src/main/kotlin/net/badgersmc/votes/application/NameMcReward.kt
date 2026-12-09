package net.badgersmc.votes.application

import java.io.IOException
import java.util.UUID

class NameMcReward(
    private val repository: VoteRepository,
    private val verifyLike: (UUID) -> Boolean,
) {
    enum class Result { UNLOCKED, ALREADY_UNLOCKED, NOT_LIKED, UNAVAILABLE }

    fun verify(player: UUID): Result {
        if (repository.hasNameMcReward(player)) return Result.ALREADY_UNLOCKED
        val liked = try {
            verifyLike(player)
        } catch (_: IOException) {
            return Result.UNAVAILABLE
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            return Result.UNAVAILABLE
        }
        if (!liked) return Result.NOT_LIKED
        return if (repository.recordNameMcReward(player)) Result.UNLOCKED else Result.ALREADY_UNLOCKED
    }
}
