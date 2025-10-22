package chepd.domain.pt.isel.chepd.domain

import java.time.Instant

class Token(
    val tokenValidationInfo: TokenValidationInfo,
    val userId: Int,
    val createdAt: Instant,
    var lastUsedAt: Instant,
)
