package com.example.myapplication.chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class User (
    val name: Name,
    val password: Password
)