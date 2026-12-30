package com.example.drivenext.domain.model

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val userId: String
)
