package pt.isel.chepd.http.model

data class UserHomeOutputModel(
    val id: Int,
    val name: String,
    val email: String,
    val balance: Int,
)
