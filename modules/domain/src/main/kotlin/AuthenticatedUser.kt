package chepd.domain

import java.time.Instant

data class AuthenticatedUser(
    val user: User,
    val token: String,
    var expiresAt: Instant,
)
