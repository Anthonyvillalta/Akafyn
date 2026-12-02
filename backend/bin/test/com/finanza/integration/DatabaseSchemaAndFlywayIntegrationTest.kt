package com.finanza.integration

import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.currency.repository.ExchangeRateRepository
import com.finanza.transaction.repository.PaymentMethodRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * Prueba de integración real contra MySQL 8 que valida Flyway (V1..V7),
 * el esquema traducido al español, Hibernate `ddl-auto=validate` sobre todas las entidades JPA
 * y los catálogos semilla.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "FINANZA_MYSQL_TEST_URL", matches = ".+")
class DatabaseSchemaAndFlywayIntegrationTest {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun registerDatasource(registry: DynamicPropertyRegistry) {
            val url = System.getenv("FINANZA_MYSQL_TEST_URL")
            if (!url.isNullOrBlank()) {
                registry.add("spring.datasource.url") { url }
                registry.add("spring.datasource.username") { System.getenv("FINANZA_MYSQL_TEST_USER") ?: "root" }
                registry.add("spring.datasource.password") { System.getenv("FINANZA_MYSQL_TEST_PASSWORD") ?: "" }
            }
        }
    }

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var transactionTypeRepository: TransactionTypeRepository

    @Autowired
    private lateinit var paymentMethodRepository: PaymentMethodRepository

    @Autowired
    private lateinit var categoryRepository: CategoryRepository

    @Autowired
    private lateinit var exchangeRateRepository: ExchangeRateRepository

    @Test
    fun `flyway migrations and hibernate schema validation should succeed with spanish schema and seeded catalogs`() {
        val tables = jdbcTemplate.queryForList(
            "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME <> 'flyway_schema_history'",
            String::class.java
        ).map { it.lowercase() }.toSet()

        val expectedSpanishTables = setOf(
            "usuarios",
            "dispositivos_usuario",
            "tokens_actualizacion",
            "codigos_recuperacion",
            "cuentas",
            "categorias",
            "tipos_transaccion",
            "metodos_pago",
            "tipos_cambio",
            "transferencias",
            "transacciones",
            "presupuestos",
            "alertas_presupuesto",
            "objetivos_ahorro",
            "aportes_ahorro",
            "transacciones_recurrentes",
            "ejecuciones_recurrentes",
            "preferencias_notificacion",
            "notificaciones",
            "registros_auditoria",
            "claves_idempotencia"
        )
        assertEquals(expectedSpanishTables, tables)

        val types = transactionTypeRepository.findAll()
        assertEquals(8, types.size)

        val paymentMethods = paymentMethodRepository.findByActiveTrueOrderByIdAsc()
        assertEquals(6, paymentMethods.size)

        val incomeCategories = categoryRepository.findAvailableForUser(0L, FlowType.INCOME)
        assertEquals(6, incomeCategories.size)
        assertTrue(incomeCategories.any { it.name == "Sueldo" })

        val expenseCategories = categoryRepository.findAvailableForUser(0L, FlowType.EXPENSE)
        assertEquals(11, expenseCategories.size)
        assertTrue(expenseCategories.any { it.name == "Alimentación" })

        val latestRates = exchangeRateRepository.findLatestRates()
        assertEquals(6, latestRates.size)
    }
}
