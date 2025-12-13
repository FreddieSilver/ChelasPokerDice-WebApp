package pt.isel.chepd.domain

import java.beans.ConstructorProperties

data class User
    @ConstructorProperties(
        "id",
        "name",
        "email",
        "passwordValidationInfo",
        "balance",
    )
    constructor(
        val id: Int,
        val name: Name,
        val email: Email,
        val passwordValidationInfo: PasswordValidationInfo,
        val balance: Int = 100,
    )
