package com.finanza

import com.finanza.config.FinanzaProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

/**
 * Punto de entrada principal del backend REST de FINANZA.
 */
@SpringBootApplication
@EnableConfigurationProperties(FinanzaProperties::class)
class FinanzaApplication

fun main(args: Array<String>) {
    runApplication<FinanzaApplication>(*args)
}
