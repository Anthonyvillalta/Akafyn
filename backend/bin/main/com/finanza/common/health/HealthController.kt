package com.finanza.common.health

import com.finanza.common.response.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class HealthStatusDto(
    val status: String,
    val service: String,
    val apiVersion: String,
    val defaultCurrency: String,
    val serverTimeUtc: Instant
)

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Estado operativo del backend FINANZA")
class HealthController {

    @GetMapping
    @Operation(summary = "Verificar disponibilidad del servicio")
    fun check(): ApiResponse<HealthStatusDto> = ApiResponse.ok(
        data = HealthStatusDto(
            status = "UP",
            service = "finanza-backend",
            apiVersion = "v1",
            defaultCurrency = "PEN",
            serverTimeUtc = Instant.now()
        ),
        message = "Servicio operativo"
    )
}
