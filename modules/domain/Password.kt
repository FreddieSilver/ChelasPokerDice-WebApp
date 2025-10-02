package com.example.myapplication.chepd.domain

@JvmInline
value class Password(
    val password: String,
) {
    init {
        require(password.isNotBlank()) { "Password cannot be empty" }
        require(password.length >= 8) { "Password must be at least 8 characters long" }
        require(password.any { it.isDigit() }) { "Password must contain at least one digit" }
        require(password.any { it.isUpperCase() }) { "Password must contain at least one uppercase letter" }
        require(password.any { it.isLowerCase() }) { "Password must contain at least one lowercase letter" }
    }
}