package chepd.domain

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInfo
}
