package com.finanza.core.ocr

import java.util.Locale

/**
 * Resultado estructurado tras analizar texto OCR de una captura de Yape, Plin, BCP, BBVA, Interbank o boleta.
 */
data class ParsedReceiptData(
    val detectedSource: String,       // "Yape", "Plin", "Banco", "Boleta"
    val kind: String,                 // "EXPENSE" o "INCOME"
    val amount: String?,              // "45.50"
    val currency: String,             // "PEN" o "USD"
    val merchantOrCounterparty: String?,
    val description: String,
    val suggestedCategoryHint: String?, // palabra clave para buscar categoría real del usuario
    val preferredAccountHint: String?   // "yape", "plin", "bcp", etc.
)

/**
 * Parser determinístico (100% offline y testeable) especializado en comprobantes peruanos:
 * Yape, Plin, BCP, Interbank, BBVA y boletas/facturas electrónicas.
 */
object ReceiptOcrParser {

    private val amountRegex = Regex(
        """(?i)(?:S/\s*|PEN\s*|US\$\s*|USD\s*|\$\s*)(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""
    )
    private val totalLineRegex = Regex(
        """(?i)(?:total|importe\s+total|monto|pagaste|recibiste|yapeaste|plineaste)\D{0,16}(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""
    )

    fun parse(rawText: String): ParsedReceiptData {
        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val fullLower = rawText.lowercase(Locale.forLanguageTag("es-PE"))

        val detectedSource = when {
            "yape" in fullLower -> "Yape"
            "plin" in fullLower -> "Plin"
            "bcp" in fullLower || "interbank" in fullLower || "bbva" in fullLower || "scotiabank" in fullLower -> "Banco"
            else -> "Boleta"
        }

        val preferredAccountHint = when {
            "yape" in fullLower -> "yape"
            "plin" in fullLower -> "plin"
            "bcp" in fullLower -> "bcp"
            "interbank" in fullLower -> "interbank"
            "bbva" in fullLower -> "bbva"
            "scotiabank" in fullLower -> "scotiabank"
            else -> null
        }

        val isIncome = "te yapearon" in fullLower ||
            "te plinearon" in fullLower ||
            "recibiste" in fullLower ||
            "abono recibido" in fullLower ||
            "ingreso recibido" in fullLower
        val kind = if (isIncome) "INCOME" else "EXPENSE"

        val currency = if ("us$" in fullLower || "usd" in fullLower || "dólar" in fullLower || "dolar" in fullLower) {
            "USD"
        } else {
            "PEN"
        }

        val amount = extractAmount(lines, rawText)
        val merchant = extractMerchantOrCounterparty(lines, detectedSource)

        val description = when {
            !merchant.isNullOrBlank() && detectedSource in listOf("Yape", "Plin") ->
                if (isIncome) "$detectedSource de $merchant" else "$detectedSource a $merchant"
            !merchant.isNullOrBlank() -> merchant
            detectedSource != "Boleta" -> if (isIncome) "Ingreso $detectedSource" else "Pago $detectedSource"
            else -> "Compra escaneada"
        }.take(100)

        val categoryHint = inferCategoryHint("$fullLower ${merchant.orEmpty().lowercase(Locale.forLanguageTag("es-PE"))}", isIncome)

        return ParsedReceiptData(
            detectedSource = detectedSource,
            kind = kind,
            amount = amount,
            currency = currency,
            merchantOrCounterparty = merchant,
            description = description,
            suggestedCategoryHint = categoryHint,
            preferredAccountHint = preferredAccountHint
        )
    }

    private fun extractAmount(lines: List<String>, rawText: String): String? {
        // 1. Prioriza líneas con "TOTAL" / "MONTO" / "IMPORTE"
        for (line in lines.asReversed()) {
            if (line.contains("subtotal", ignoreCase = true) || line.contains("igv", ignoreCase = true)) continue
            val m = totalLineRegex.find(line)
            if (m != null) {
                normalizeAmount(m.groupValues[1])?.let { return it }
            }
        }
        // 2. Busca cualquier monto con prefijo S/ o US$
        val matches = amountRegex.findAll(rawText)
            .mapNotNull { normalizeAmount(it.groupValues[1]) }
            .toList()
        if (matches.isNotEmpty()) {
            // En Yape/Plin el monto principal suele ser el primero o el mayor si hay comisiones
            return matches.maxByOrNull { it.toDoubleOrNull() ?: 0.0 }
        }
        return null
    }

    private fun normalizeAmount(raw: String): String? {
        val cleaned = if (raw.contains(",") && raw.contains(".")) {
            raw.replace(",", "")
        } else if (raw.contains(",") && raw.substringAfterLast(",").length == 2) {
            raw.replace(",", ".")
        } else {
            raw.replace(",", "")
        }
        val num = cleaned.toDoubleOrNull() ?: return null
        if (num <= 0.0 || num > 999_999_999.0) return null
        return if (cleaned.contains(".")) cleaned else String.format(Locale.US, "%.2f", num)
    }

    private fun extractMerchantOrCounterparty(lines: List<String>, source: String): String? {
        val noiseKeywords = listOf(
            "yapeaste", "te yapearon", "plineaste", "te plinearon", "operación", "operacion",
            "nro.", "n°", "fecha", "hora", "comprobante", "compartir", "nuevo yapeo",
            "destino", "origen", "código", "codigo", "seguridad", "gratis", "comisión",
            "boleta", "factura", "ruc", "igv", "subtotal", "total", "gracias", "exitoso",
            "exitosa", "celular", "teléfono", "banco", "transferencia", "bcp", "plin", "yape"
        )

        // En Yape/Plin, suele haber una etiqueta "Para:" / "Enviado a" / "De:" o la línea justo después del monto
        for (i in lines.indices) {
            val lower = lines[i].lowercase(Locale.forLanguageTag("es-PE"))
            if (lower.startsWith("para:") || lower.startsWith("de:") || lower.startsWith("a:") ||
                lower == "enviado a" || lower == "recibido de" || lower == "beneficiario"
            ) {
                val inline = lines[i].substringAfter(":", "").trim()
                if (inline.length >= 3) return inline.take(80)
                if (i + 1 < lines.size) {
                    val next = lines[i + 1]
                    if (isPlausibleName(next, noiseKeywords)) return next.take(80)
                }
            }
        }

        // En Yape/Plin, el nombre del destinatario suele aparecer justo después de la línea del monto S/
        if (source == "Yape" || source == "Plin") {
            val amountIdx = lines.indexOfFirst { amountRegex.containsMatchIn(it) }
            if (amountIdx >= 0) {
                for (j in (amountIdx + 1)..(amountIdx + 3).coerceAtMost(lines.lastIndex)) {
                    val candidate = lines[j]
                    if (isPlausibleName(candidate, noiseKeywords)) return candidate.take(80)
                }
            }
        }

        // Para boletas / comercios: primera línea limpia con letras (razón social / nombre del local)
        return lines.firstOrNull { isPlausibleName(it, noiseKeywords) }?.take(80)
    }

    private fun isPlausibleName(line: String, noiseKeywords: List<String>): Boolean {
        if (line.length !in 3..70) return false
        val letterCount = line.count { it.isLetter() }
        if (letterCount < 3) return false
        if (amountRegex.containsMatchIn(line)) return false
        if (Regex("""^\d{1,2}[/-]\d{1,2}[/-]\d{2,4}.*""").matches(line)) return false
        val lower = line.lowercase(Locale.forLanguageTag("es-PE"))
        if (noiseKeywords.any { lower == it || lower.startsWith("$it ") || lower.contains("ruc") }) return false
        return true
    }

    private fun inferCategoryHint(text: String, isIncome: Boolean): String? {
        if (isIncome) {
            return when {
                "sueldo" in text || "planilla" in text || "haberes" in text -> "sueldo"
                "venta" in text || "negocio" in text -> "negocio"
                else -> "otros"
            }
        }
        return when {
            listOf("tambo", "oxxo", "plaza vea", "metro", "wong", "vivanda", "mass", "poller", "restaur", "cafe", "café", "starbucks", "rappi", "pedidosya", "bembos", "kfc", "mcdonald", "chifa", "panader", "menu", "menú", "almuerzo", "ceviche").any { it in text } -> "aliment"
            listOf("uber", "didi", "cabify", "indrive", "grifo", "primax", "repsol", "petroperu", "peaje", "metropolitano", "taxi", "combustible").any { it in text } -> "transport"
            listOf("inkafarma", "mifarma", "botica", "farmacia", "clinica", "clínica", "hospital", "salud", "dental").any { it in text } -> "salud"
            listOf("enel", "luz del sur", "sedapal", "claro", "movistar", "entel", "bitel", "win", "calidda", "internet", "recibo").any { it in text } -> "servici"
            listOf("netflix", "spotify", "disney", "hbo", "youtube", "cineplanet", "cinemark", "steam", "playstation").any { it in text } -> "entreten"
            listOf("univ", "instituto", "curso", "udemy", "platzi", "colegio", "librer").any { it in text } -> "educac"
            listOf("alquiler", "renta", "mantenimiento", "condominio", "hogar", "promart", "sodimac").any { it in text } -> "viviend"
            else -> null
        }
    }
}
