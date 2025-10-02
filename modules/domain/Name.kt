package com.example.myapplication.chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class Name (
    val name: String
) {
    init {
        require(name.isNotEmpty()){"Name cannot be empty"}
        require(name.isNotBlank()){"Name cannot be blank"}
    }
}