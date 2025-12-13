package pt.isel.chepd.domain

data class AuthenticatedUser(
    val user: User,
    val token: String,
)
