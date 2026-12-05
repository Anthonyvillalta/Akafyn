package com.finanza.core.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptOcrParserTest {

    @Test
    fun `parsea captura de Yape gasto con monto, comercio y categoria alimentacion`() {
        val raw = """
            ¡Yapeaste!
            S/ 28.50
            Tambo+ Miraflores
            05 dic. 2026 - 14:32
            Nro. de operación 09812345
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)

        assertEquals("Yape", parsed.detectedSource)
        assertEquals("EXPENSE", parsed.kind)
        assertEquals("28.50", parsed.amount)
        assertEquals("PEN", parsed.currency)
        assertEquals("yape", parsed.preferredAccountHint)
        assertEquals("Tambo+ Miraflores", parsed.merchantOrCounterparty)
        assertEquals("Yape a Tambo+ Miraflores", parsed.description)
        assertEquals("aliment", parsed.suggestedCategoryHint)
    }

    @Test
    fun `parsea captura de Yape ingreso recibido`() {
        val raw = """
            ¡Te yapearon!
            S/ 150.00
            De: Carlos Mendoza
            Nro. de operación 99182736
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)

        assertEquals("Yape", parsed.detectedSource)
        assertEquals("INCOME", parsed.kind)
        assertEquals("150.00", parsed.amount)
        assertEquals("Carlos Mendoza", parsed.merchantOrCounterparty)
        assertEquals("Yape de Carlos Mendoza", parsed.description)
    }

    @Test
    fun `parsea captura de Plin gasto transporte`() {
        val raw = """
            ¡Plineaste!
            S/ 42.00
            Para: Uber Peru
            Comisión gratis
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)

        assertEquals("Plin", parsed.detectedSource)
        assertEquals("EXPENSE", parsed.kind)
        assertEquals("42.00", parsed.amount)
        assertEquals("plin", parsed.preferredAccountHint)
        assertEquals("transport", parsed.suggestedCategoryHint)
    }

    @Test
    fun `parsea boleta peruana priorizando linea TOTAL sobre subtotal e IGV`() {
        val raw = """
            INKAFARMA S.A.C.
            RUC 20331066703
            BOLETA DE VENTA ELECTRONICA
            SUBTOTAL S/ 40.00
            IGV S/ 7.20
            IMPORTE TOTAL S/ 47.20
            GRACIAS POR SU COMPRA
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)

        assertEquals("Boleta", parsed.detectedSource)
        assertEquals("EXPENSE", parsed.kind)
        assertEquals("47.20", parsed.amount)
        assertEquals("salud", parsed.suggestedCategoryHint)
        assertTrue(parsed.merchantOrCounterparty?.contains("INKAFARMA", ignoreCase = true) == true)
    }

    @Test
    fun `parsea comprobante bancario BCP en dolares`() {
        val raw = """
            BCP Banca Movil
            Transferencia exitosa
            Monto US$ 120.50
            Para: Netflix Streaming
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)

        assertEquals("Banco", parsed.detectedSource)
        assertEquals("EXPENSE", parsed.kind)
        assertEquals("USD", parsed.currency)
        assertEquals("120.50", parsed.amount)
        assertEquals("bcp", parsed.preferredAccountHint)
        assertEquals("entreten", parsed.suggestedCategoryHint)
    }
}
