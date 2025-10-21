package chepd.domain

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class Invitation(
    val code: String,
    val createdAt: LocalDateTime,
) {
    fun validUntil(): LocalDateTime {
        return createdAt.plusDays(7)
    }
}
