package pt.isel.chepd.http.model

data class UserCreateTokenInputModel(
    val email: String,
    val password: String,
)
