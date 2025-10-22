package pt.isel.chepd.services.user

sealed class TokenError {
    data object UserOrPasswordAreInvalid : TokenError()
}
