package com.finanza.core.network

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal

/**
 * Serializador exacto para `BigDecimal` compatible con la salida en texto plano del backend.
 */
object BigDecimalStringSerializer : KSerializer<BigDecimal> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinanzaBigDecimal", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: BigDecimal) {
        encoder.encodeString(value.toPlainString())
    }

    override fun deserialize(decoder: Decoder): BigDecimal {
        return if (decoder is JsonDecoder) {
            val raw = decoder.decodeJsonElement().jsonPrimitive.content
            raw.toBigDecimal()
        } else {
            decoder.decodeString().toBigDecimal()
        }
    }
}

@Serializable
data class ApiResponseDto<T>(
    val success: Boolean,
    val message: String = "",
    val data: T? = null,
    val error: ApiErrorDto? = null,
    val timestamp: String = "",
    val traceId: String = ""
)

@Serializable
data class ApiErrorDto(
    val code: String = "UNKNOWN_ERROR",
    val details: List<String> = emptyList(),
    val fieldErrors: Map<String, String> = emptyMap()
)

@Serializable
data class PageResponseDto<T>(
    val content: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0L,
    val totalPages: Int = 0,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false
)
