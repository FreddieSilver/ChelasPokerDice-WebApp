package chepd.domain

import kotlinx.serialization.Serializable
import org.jdbi.v3.core.mapper.reflect.JdbiConstructor
import java.beans.ConstructorProperties

@Serializable
data class User @ConstructorProperties(
    "id",
    "name",
    "email",
    "passwordValidationInfo",
    "balance"
) constructor(
    val id: Int,
    val name: Name,
    val email: Email,
    val passwordValidationInfo: PasswordValidationInfo,
    val balance: Int = 100
)