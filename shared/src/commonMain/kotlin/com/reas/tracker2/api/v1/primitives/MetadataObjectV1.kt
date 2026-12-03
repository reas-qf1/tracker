package com.reas.tracker2.api.v1.primitives

import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import kotlin.uuid.Uuid

class MetadataObjectV1Serializer : JsonTransformingSerializer<MetadataObjectV1>(MetadataObjectV1.generatedSerializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement {
        if (element is JsonObject) {
            return element
        }
        if (element is JsonPrimitive && element.isString) {
            return buildJsonObject { put("name", element.content) }
        }
        throw IllegalArgumentException("metadata fields must be either objects or strings")
    }
}

@KeepGeneratedSerializer
@Serializable(with = MetadataObjectV1Serializer::class)
data class MetadataObjectV1(
    val id: Long?,
    val name: String?,
    val mbid: String?,
) {
    init {
        require((if (id != null) 1 else 0) + (if (name != null) 1 else 0) + (if (mbid != null) 1 else 0) == 1) {
            "exactly one of the fields must be required: id, name, mbid"
        }
        require(id == null || id > 0) { "id must be greater than 0" }
        require(name == null || name.isNotBlank()) { "name must not be blank" }
        require(mbid == null || Uuid.parseHexDashOrNull(mbid) != null) { "mbid must be a valid UUID" }
    }
}
