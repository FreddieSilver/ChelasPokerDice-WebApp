package chepd.domain.pt.isel.chepd.domain

data class Description(
    val description: String,
) {
    init {
        require(description.isNotEmpty()) { "Description cannot be empty" }
        require(description.isNotBlank()) { "Description cannot be blank" }
    }
}
