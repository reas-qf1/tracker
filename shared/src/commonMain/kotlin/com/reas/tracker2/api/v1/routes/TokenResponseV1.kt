package com.reas.tracker2.api.v1.routes

import kotlinx.serialization.Serializable

@Serializable
data class TokenResponseV1(
    val token: String,
)
