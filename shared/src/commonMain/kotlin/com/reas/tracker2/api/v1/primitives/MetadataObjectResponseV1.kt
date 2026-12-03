package com.reas.tracker2.api.v1.primitives

import kotlinx.serialization.Serializable

@Serializable
data class MetadataObjectResponseV1(
    val id: Long?,
    val name: String?,
    val mbid: String?,
)
