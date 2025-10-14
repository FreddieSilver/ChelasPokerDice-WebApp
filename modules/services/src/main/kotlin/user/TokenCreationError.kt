package chepd.services.user

sealed class TokenCreationError {
    data object UserOrPasswordAreInvalid : TokenCreationError()
}