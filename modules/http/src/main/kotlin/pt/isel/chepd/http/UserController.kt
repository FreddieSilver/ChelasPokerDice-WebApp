package pt.isel.chepd.http

import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.isel.chepd.domain.AuthenticatedUser
import pt.isel.chepd.http.model.UserCreateTokenInputModel
import pt.isel.chepd.http.model.UserCreateTokenOutputModel
import pt.isel.chepd.http.model.UserHomeOutputModel
import pt.isel.chepd.http.model.UserInput
import pt.isel.chepd.services.Either
import pt.isel.chepd.services.Failure
import pt.isel.chepd.services.Success
import pt.isel.chepd.services.user.TokenError
import pt.isel.chepd.services.user.UserError
import pt.isel.chepd.services.user.UserServices

@RestController
class UserController(
    private val userService: UserServices,
    private val requestTokenProcessor: RequestTokenProcessor,
) {
    @PostMapping("/api/users")
    fun createUser(
        @RequestBody userInput: UserInput,
    ): ResponseEntity<*> {
        val result: Either<UserError, AuthenticatedUser> =
            userService
                .createUser(userInput.name, userInput.email, userInput.password, userInput.invitationCode)

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .header(
                        "Location",
                        "/api/users/${result.value.user.id}",
                    ).build<Unit>()

            is Failure ->
                when (result.value) {
                    is UserError.EmailInUse ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "E-mail is already in use"))

                    UserError.BadPassword ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(
                                mapOf(
                                    "title" to "Password should have at least 4 characters, " +
                                        "one uppercase letter, one lowercase letter and one number",
                                ),
                            )

                    UserError.BadCredentials ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "User or password are invalid"))
                    UserError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "There's no user with the given e-mail or password"))
                    UserError.InvalidInvitation ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "The invitation code is invalid"))
                    UserError.InvitationExpired ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "The invitation code has expired"))
                }
        }
    }

    @PostMapping("/api/users/login")
    fun login(
        @RequestBody input: UserCreateTokenInputModel,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.email, input.password)
        return when (res) {
            is Success -> {
                val clientCookie = requestTokenProcessor.createClientCookie(res.value.token, 60 * 60 * 24L)
                val sessionCookie = requestTokenProcessor.createSessionCookie(res.value.token, 60 * 60 * 24L)

                ResponseEntity
                    .status(HttpStatus.OK)
                    .header(HttpHeaders.SET_COOKIE, clientCookie.toString())
                    .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                    .body(UserCreateTokenOutputModel(res.value.token))
            }

            is Failure ->
                when (res.value) {
                    TokenError.UserOrPasswordAreInvalid ->
                        ResponseEntity
                            .status(HttpStatus.BAD_REQUEST)
                            .body(mapOf("title" to "User or password are invalid"))
                }
        }
    }

    @PostMapping("api/logout")
    fun logout(user: AuthenticatedUser): ResponseEntity<*> {
        userService.revokeToken(user.token)
        val responseCookie = requestTokenProcessor.createDeletionCookie()
        return ResponseEntity.status(204)
            .header(HttpHeaders.SET_COOKIE, responseCookie.toString())
            .build<Unit>()
    }

    @GetMapping("/api/users/about")
    fun about(user: AuthenticatedUser): ResponseEntity<*> {
        return when (val res = userService.getInfo(user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(res.value)
            is Failure ->
                when (res.value) {
                    UserError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "User not found"))

                    else -> {
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't retrieve user info"))
                    }
                }
        }
    }

    @GetMapping("/api/me")
    fun userHome(user: AuthenticatedUser): ResponseEntity<*> {
        return when (val res = userService.getUserById(user.user.id)) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(UserHomeOutputModel(
                        id = res.value.id,
                        name = res.value.name.name,
                        email = res.value.email.email,
                        balance = res.value.balance,
                    ))
            is Failure ->
                when (res.value) {
                    UserError.UserNotFound ->
                        ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(mapOf("title" to "User not found"))

                    else -> {
                        ResponseEntity
                            .status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(mapOf("title" to "Couldn't retrieve user info"))
                    }
                }
        }
    }

    @GetMapping("/api/invite")
    fun createInvitation(user: AuthenticatedUser): ResponseEntity<*> {
        val res = userService.createInvitation()
        return ResponseEntity.status(HttpStatus.OK).body(res)
    }
}
