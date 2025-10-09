package chepd.services

import UserError
import UsersDomainConfig
import chepd.domain.*
import chepd.repository.PasswordValidationInfo
import chepd.repository.TokenEncoder
import chepd.repository.UserRepository
import jakarta.inject.Named
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Clock



@Named
class UserServices(
    private val passwordEncoder: PasswordEncoder,
    private val tokenEncoder: TokenEncoder,
    private val config : UsersDomainConfig,
    private val userRepository: UserRepository,
    private val clock : Clock
) {

    fun createPasswordValidationInfo(password: String) =
        PasswordValidationInfo(
            validationInfo = passwordEncoder.encode(password)
        )

    fun verifyPassword(password: String) =
        password.isNotBlank() && password.length >= 8 && password.any { it.isDigit() }
                && password.any { it.isUpperCase() } && password.any { it.isLowerCase() }

    fun createUser(name:String, email:String, password:String):Either<UserError, User>{
        if (!verifyPassword(password)) return failure(UserError.BadPassword)
        if (userRepository.findByEmail(email) != null) return failure(UserError.EmailInUse)
        val passValidationInfo = createPasswordValidationInfo(password)
        return success(userRepository.createUser(Name(name), Email(email), passValidationInfo))
    }

}