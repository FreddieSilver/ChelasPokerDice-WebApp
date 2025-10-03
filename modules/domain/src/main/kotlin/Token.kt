import chepd.domain.User
import java.time.LocalDateTime

class Token (
    val token: String,
    val user: User,
    val expiresAt: LocalDateTime
)