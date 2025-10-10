package chepd.services

import UserError
import chepd.domain.*
import chepd.repository.UserRepository
import jakarta.inject.Named
import org.springframework.security.crypto.password.PasswordEncoder
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.util.Base64.getUrlEncoder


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

    private fun validatePassword(password: String, validationInfo: PasswordValidationInfo) =
        passwordEncoder.matches(password, validationInfo.validationInfo)


    fun verifyPassword(password: String) =
        password.isNotBlank() && password.length >= 8 && password.any { it.isDigit() }
                && password.any { it.isUpperCase() } && password.any { it.isLowerCase() }

    fun createUser(name:String, email:String, password:String):Either<UserError, User>{
        if (!verifyPassword(password)) return failure(UserError.BadPassword)
        if (userRepository.findByEmail(email) != null) return failure(UserError.EmailInUse)
        val passValidationInfo = createPasswordValidationInfo(password)
        return success(userRepository.createUser(Name(name), Email(email), passValidationInfo))
    }

    fun createToken(email:String, password: String ):Either<UserError, TokenExternalInfo>{
        if (email.isBlank() || password.isBlank()) return failure(UserError.BadCredentials)
        val user = userRepository.findByEmail(email) ?: return failure(UserError.UserNotFound)
        if (!validatePassword(password, user.passwordValidationInfo)) return failure(UserError.BadCredentials)
        val tokenValue = generateToken()
        val now = clock.instant()
        val token = Token(
            tokenValidationInfo = tokenEncoder.createValidationInformation(tokenValue),
            userId = user.id,
            createdAt = now,
            lastUsedAt = now
        )
        userRepository.createToken(token,config.maxTokensPerUser)
        return success(TokenExternalInfo(tokenValue, getTokenExpiration(token) ))
    }

    private fun generateToken():String =
        ByteArray(config.tokenSizeInBytes).let { byteArray ->
            SecureRandom.getInstanceStrong().nextBytes(byteArray)
            getUrlEncoder().encodeToString(byteArray)
    }

    private fun getTokenExpiration(token: Token):Instant{
        val absoluteExpiration = token.createdAt + config.tokenTtl
        val rollingExpiration = token.lastUsedAt + config.tokenRollingTtl
        return if (absoluteExpiration < rollingExpiration) absoluteExpiration else rollingExpiration
    }

}