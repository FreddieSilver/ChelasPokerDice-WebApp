package chepd.domain

@JvmInline
value class Email(
    val email: String,
) {
    init {
        require(checkFormat(email)) { "E-mail is invalid" }
        require(email.isNotBlank()) { "E-mail can't be empty" }
    }

    companion object {
        fun checkFormat(email: String): Boolean {
            val regex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
            return email.matches(regex)
        }

        fun isNotBlank(email: String): Boolean = email.isNotBlank()
    }
}