package chepd.domain

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class Invitation(
    val code: String,
    val createdBy: User,
    val createdAt: LocalDateTime,
    val usedBy: User? = null,
    val usedAt: LocalDateTime? = null,
) {
    fun validUntil(): LocalDateTime {
        return createdAt.plusDays(7)
    }
}
