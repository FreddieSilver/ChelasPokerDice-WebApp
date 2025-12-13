package pt.isel.chepd.services.user

import jakarta.inject.Named
import org.springframework.security.crypto.password.PasswordEncoder
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.domain.Email
import pt.isel.chepd.domain.Invitation
import pt.isel.chepd.domain.Name
import pt.isel.chepd.domain.PasswordValidationInfo
import pt.isel.chepd.domain.PlayerStatsDTO
import pt.isel.chepd.domain.Token
import pt.isel.chepd.domain.TokenEncoder
import pt.isel.chepd.domain.TokenExternalInfo
import pt.isel.chepd.domain.User
import pt.isel.chepd.domain.UsersDomainConfig
import pt.isel.chepd.repository.TransactionManager
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.failure
import pt.isel.chepd.services.success
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.util.Base64.getUrlDecoder
import java.util.Base64.getUrlEncoder

@Named
class UserServices(
    private val passwordEncoder: PasswordEncoder,
    private val tokenEncoder: TokenEncoder,
    private val config: UsersDomainConfig,
    private val trxManager: TransactionManager,
    private val clock: Clock,
) {
    private fun createPasswordValidationInfo(password: String) =
        PasswordValidationInfo(
            validationInfo = passwordEncoder.encode(password),
        )

    private fun validatePassword(
        password: String,
        validationInfo: PasswordValidationInfo,
    ) = passwordEncoder.matches(password, validationInfo.validationInfo)

    private fun isSafePassword(password: String) =
        password.length >= 4 &&
            password.any { it.isDigit() } &&
            password.any { it.isUpperCase() } &&
            password.any { it.isLowerCase() } &&
            password.isNotBlank()

    private fun verifyPassword(password: String) =
        password.isNotBlank() && password.length >= 8 && password.any { it.isDigit() } &&
            password.any { it.isUpperCase() } && password.any { it.isLowerCase() }

    fun createUser(
        name: String,
        email: String,
        password: String,
        invitationCode: String,
    ): Either<UserError, AuthenticatedUser> {
        if (!isSafePassword(password)) {
            return failure(UserError.BadPassword)
        }

        val passwordValidationInfo = createPasswordValidationInfo(password)

        return trxManager.run {
            val invitation =
                repoUsers.findInvitationByCode(invitationCode)
                    ?: return@run failure(UserError.InvalidInvitation)

            if (LocalDateTime.now() > invitation.validUntil()) {
                return@run failure(UserError.InvitationExpired)
            }

            if (repoUsers.findByEmail(email) != null) {
                return@run failure(UserError.EmailInUse)
            }
            val participant = repoUsers.createUser(Name(name), Email(email), passwordValidationInfo)

            val tokenValue = generateToken()
            val now = clock.instant()
            val newToken =
                Token(
                    tokenEncoder.createValidationInformation(tokenValue),
                    participant.id,
                    createdAt = now,
                    lastUsedAt = now,
                )
            val tokenExternalInfo =
                TokenExternalInfo(
                    tokenValue = tokenValue,
                    tokenExpiration = getTokenExpiration(newToken),
                )
            repoUsers.createToken(newToken, config.maxTokensPerUser)

            success(
                AuthenticatedUser(
                    user = participant,
                    token = newToken.tokenValidationInfo.validationInfo,
                ),
            )
        }
    }

    fun createToken(
        email: String,
        password: String,
    ): Either<TokenError, AuthenticatedUser> {
        if (email.isBlank() || password.isBlank()) {
            return failure(TokenError.UserOrPasswordAreInvalid)
        }
        return trxManager.run {
            val user: User =
                repoUsers.findByEmail(email)
                    ?: return@run failure(TokenError.UserOrPasswordAreInvalid)
            if (!validatePassword(password, user.passwordValidationInfo)) {
                return@run failure(TokenError.UserOrPasswordAreInvalid)
            }
            val tokenValue = generateToken()
            val now = clock.instant()
            val newToken =
                Token(
                    tokenEncoder.createValidationInformation(tokenValue),
                    user.id,
                    createdAt = now,
                    lastUsedAt = now,
                )
            repoUsers.createToken(newToken, config.maxTokensPerUser)
            Either.Right(
                AuthenticatedUser(
                    user = user,
                    token = newToken.tokenValidationInfo.validationInfo,
                ),
            )
        }
    }

    private fun generateToken(): String =
        ByteArray(config.tokenSizeInBytes).let { byteArray ->
            SecureRandom.getInstanceStrong().nextBytes(byteArray)
            getUrlEncoder().encodeToString(byteArray)
        }

    private fun getTokenExpiration(token: Token): Instant {
        val absoluteExpiration = token.createdAt + config.tokenTtl
        val rollingExpiration = token.lastUsedAt + config.tokenRollingTtl
        return if (absoluteExpiration < rollingExpiration) absoluteExpiration else rollingExpiration
    }

    fun getUserByToken(token: String): User? {
        if (!canBeToken(token)) {
            return null
        }
        return trxManager.run {
            val tokenValidationInfo = tokenEncoder.createValidationInformation(token)
            val userAndToken: Pair<User, Token>? = repoUsers.getTokenByTokenValidationInfo(tokenValidationInfo)
            if (userAndToken != null && isTokenTimeValid(clock, userAndToken.second)) {
                repoUsers.updateTokenLastUsed(userAndToken.second, clock.instant())
                userAndToken.first
            } else {
                null
            }
        }
    }

    private fun canBeToken(token: String): Boolean =
        try {
            getUrlDecoder().decode(token).size == config.tokenSizeInBytes
        } catch (ex: IllegalArgumentException) {
            false
        }

    private fun isTokenTimeValid(
        clock: Clock,
        token: Token,
    ): Boolean {
        val now = clock.instant()
        return token.createdAt <= now &&
            Duration.between(now, token.createdAt) <= config.tokenTtl &&
            Duration.between(now, token.lastUsedAt) <= config.tokenRollingTtl
    }

    fun revokeToken(token: String): Boolean {
        val tokenValidationInfo = tokenEncoder.createValidationInformation(token)
        return trxManager.run {
            repoUsers.removeTokenByValidationInfo(tokenValidationInfo)
            true
        }
    }

    fun createInvitation(): Invitation {
        return trxManager.run {
            repoUsers.createInvitation(Invitation(generateToken().take(12), LocalDateTime.now()))
        }
    }

    fun getInfo(userId: Int): Either<UserError, PlayerStatsDTO> {
        return trxManager.run {
            val aboutInfo =
                repoUsers.findPlayerStats(userId = userId)
                    ?: return@run failure(UserError.UserNotFound)
            success(PlayerStatsDTO.from(aboutInfo))
        }
    }
}
