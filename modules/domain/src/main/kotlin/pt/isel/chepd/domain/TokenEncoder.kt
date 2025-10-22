package chepd.domain.pt.isel.chepd.domain

interface TokenEncoder {
    fun createValidationInformation(token: String): TokenValidationInfo
}
