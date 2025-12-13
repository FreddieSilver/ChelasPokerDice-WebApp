package pt.isel.chepd.http.model

data class UserInput(
    val name: String,
    val email: String,
    val password: String,
    val invitationCode: String,
)
