package pt.isel.chepd.http

import org.springframework.http.ResponseCookie
import org.springframework.stereotype.Component
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.services.user.UserServices

@Component
class RequestTokenProcessor(
    val usersService: UserServices,
) {
    fun processAuthorizationHeaderValue(authorizationValue: String?): AuthenticatedUser? {
        if (authorizationValue == null) {
            return null
        }
        val parts = authorizationValue.trim().split(" ")
        if (parts.size != 2) {
            return null
        }
        if (parts[0].lowercase() != SCHEME) {
            return null
        }
        return usersService.getUserByToken(parts[1])?.let {
            AuthenticatedUser(
                it,
                parts[1],
            )
        }
    }

    fun createClientCookie(
        tokenValue: String,
        timetoLive: Long,
    ): ResponseCookie {
        return ResponseCookie.from(TOKEN_COOKIE_NAME, tokenValue)
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/")
            .maxAge(timetoLive)
            .build()
    }

    fun createSessionCookie(
        tokenValue: String,
        timetoLive: Long,
    ): ResponseCookie {
        return ResponseCookie.from(TOKEN_COOKIE_NAME, tokenValue)
            .httpOnly(false)
            .secure(true)
            .sameSite("Strict")
            .path("/")
            .maxAge(timetoLive)
            .build()
    }

    fun createDeletionCookie(): ResponseCookie {
        return ResponseCookie.from(TOKEN_COOKIE_NAME, "")
            .httpOnly(true)
            .secure(true)
            .sameSite("Strict")
            .path("/")
            .maxAge(0)
            .build()
    }

    companion object {
        const val SCHEME = "bearer"
        const val TOKEN_COOKIE_NAME = "token"
    }
}
