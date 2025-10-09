package chepd.repository

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInfo
}