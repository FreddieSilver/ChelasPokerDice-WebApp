package pt.isel.chepd.http.model

data class LobbyInput(
    val expectedUsers: Int,
    val rounds: Int,
    val anteValue: Int,
    val name: String,
    val description: String,
)
