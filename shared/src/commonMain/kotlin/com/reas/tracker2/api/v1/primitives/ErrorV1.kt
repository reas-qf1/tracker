package com.reas.tracker2.api.v1.primitives

import kotlinx.serialization.Serializable

@Serializable
data class ErrorV1(
    val error: String,
    // for debugging
    val trace: String? = null,
)
