package pt.isel.chepd.http.model

import pt.isel.chepd.domain.DiceFace

data class PlayerTurn(
    val faces: List<DiceFace>,
)
