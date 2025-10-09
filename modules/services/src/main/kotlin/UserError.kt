sealed class UserError {
    data object EmailInUse : UserError()

    data object BadPassword : UserError()
}
