package chepd.http

import chepd.domain.AuthenticatedUser
import chepd.domain.User
import chepd.http.model.Problem
import chepd.http.model.UserCreateTokenInputModel
import chepd.http.model.UserCreateTokenOutputModel
import chepd.http.model.UserInput
import chepd.http.model.UserHomeOutputModel
import chepd.services.Either
import chepd.services.Failure
import chepd.services.Success
import chepd.services.user.TokenCreationError
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import chepd.services.user.UserError
import chepd.services.user.UserServices

@RestController
class UserController(
    private val userService: UserServices,
) {
    @PostMapping("/api/users")
    fun createUser(
        @RequestBody userInput: UserInput,
    ): ResponseEntity<*> {
        val result: Either<UserError, User> =
            userService
                .createUser(userInput.name, userInput.email, userInput.password)

        return when (result) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.CREATED)
                    .header(
                        "Location",
                        "/api/users/${result.value.id}",
                    ).build<Unit>()

            is Failure ->
                when (result.value) {
                    is UserError.EmailInUse ->
                        Problem.EmailAlreadyInUse.response(
                            HttpStatus.BAD_REQUEST,
                        )

                    UserError.BadPassword ->
                        Problem.InsecurePassword.response(
                            HttpStatus.BAD_REQUEST,
                        )

                    UserError.BadCredentials ->
                        Problem.UserOrPasswordAreInvalid.response(
                            HttpStatus.BAD_REQUEST,
                        )
                    UserError.UserNotFound ->
                        Problem.UserOrPasswordAreInvalid.response(
                            HttpStatus.BAD_REQUEST,
                        )
                }
        }
    }

    @PostMapping("/api/users/token")
    fun token(
        @RequestBody input: UserCreateTokenInputModel,
    ): ResponseEntity<*> {
        val res = userService.createToken(input.email, input.password)
        return when (res) {
            is Success ->
                ResponseEntity
                    .status(HttpStatus.OK)
                    .body(UserCreateTokenOutputModel(res.value.tokenValue))

            is Failure ->
                when (res.value) {
                    TokenCreationError.UserOrPasswordAreInvalid ->
                        Problem.UserOrPasswordAreInvalid.response(HttpStatus.BAD_REQUEST)
                }
        }
    }

    @PostMapping("api/logout")
    fun logout(user: AuthenticatedUser) {
        userService.revokeToken(user.token)
    }

    @GetMapping("/api/me")
    fun userHome(userAuthenticatedUser: AuthenticatedUser): ResponseEntity<UserHomeOutputModel> =
        ResponseEntity
            .status(HttpStatus.OK)
            .body(
                UserHomeOutputModel(
                    id = userAuthenticatedUser.user.id,
                    name = userAuthenticatedUser.user.name.name,
                    email = userAuthenticatedUser.user.email.email,
                ),
            )
}
