package chepd.services.user

sealed class UserError {
    data object EmailInUse : UserError()

    data object BadPassword : UserError()

    data object BadCredentials : UserError()

    data object UserNotFound : UserError()
}
