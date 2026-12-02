package com.finanza.config

import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/**
 * Habilita tareas programadas para ejecución de gastos recurrentes y alertas financieras.
 */
@Configuration
@EnableScheduling
class SchedulingConfig
