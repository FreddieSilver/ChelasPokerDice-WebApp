package chepd.domain.pt.isel.chepd.domain

import java.time.LocalDateTime

data class Invitation(
    val code: String,
    val createdAt: LocalDateTime,
) {
    fun validUntil(): LocalDateTime {
        return createdAt.plusDays(7)
    }
}
