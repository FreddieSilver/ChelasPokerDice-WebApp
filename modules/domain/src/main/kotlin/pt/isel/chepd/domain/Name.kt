package chepd.domain.pt.isel.chepd.domain


data class Name(
    val name: String,
) {
    init {
        require(name.isNotEmpty()) { "Name cannot be empty" }
        require(name.isNotBlank()) { "Name cannot be blank" }
    }
}
