package com.finanza.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Documentación OpenAPI 3 / Swagger UI para los endpoints REST `/api/v1/`.
 */
@Configuration
class OpenApiConfig {

    @Bean
    fun finanzaOpenApi(): OpenAPI {
        val securitySchemeName = "bearerAuth"
        return OpenAPI()
            .info(
                Info()
                    .title("FINANZA API REST")
                    .version("v1")
                    .description(
                        "Plataforma de finanzas personales orientada al mercado peruano (PEN - S/) " +
                            "con soporte multi-moneda, contabilidad ACID e idempotencia."
                    )
                    .contact(Contact().name("FINANZA Engineering"))
            )
            .addSecurityItem(SecurityRequirement().addList(securitySchemeName))
            .components(
                Components().addSecuritySchemes(
                    securitySchemeName,
                    SecurityScheme()
                        .name(securitySchemeName)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                )
            )
    }
}
