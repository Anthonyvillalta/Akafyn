package com.finanza.config

import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.databind.JsonSerializer
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.databind.SerializerProvider
import com.fasterxml.jackson.databind.module.SimpleModule
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.math.BigDecimal
import java.util.TimeZone

/**
 * Configuración global de Jackson para fechas ISO-8601 en UTC y serialización exacta de BigDecimal.
 */
@Configuration
class JacksonConfig {

    @Bean
    fun jacksonCustomizer(): Jackson2ObjectMapperBuilderCustomizer = Jackson2ObjectMapperBuilderCustomizer { builder ->
        val bigDecimalModule = SimpleModule().apply {
            addSerializer(BigDecimal::class.java, object : JsonSerializer<BigDecimal>() {
                override fun serialize(value: BigDecimal, gen: JsonGenerator, serializers: SerializerProvider) {
                    gen.writeString(value.toPlainString())
                }
            })
        }
        builder.modulesToInstall(bigDecimalModule)
        builder.timeZone(TimeZone.getTimeZone("UTC"))
        builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }
}
