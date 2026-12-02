package com.finanza.report.service

import com.finanza.common.util.ReportPeriod
import com.lowagie.text.Document
import com.lowagie.text.Element
import com.lowagie.text.Font
import com.lowagie.text.FontFactory
import com.lowagie.text.PageSize
import com.lowagie.text.Paragraph
import com.lowagie.text.Phrase
import com.lowagie.text.pdf.PdfPCell
import com.lowagie.text.pdf.PdfPTable
import com.lowagie.text.pdf.PdfWriter
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.springframework.stereotype.Service
import java.awt.Color
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Generación de reportes financieros en PDF (OpenPDF) y Excel `.xlsx` (Apache POI).
 */
@Service
class ReportExportService(
    private val dashboardReportService: DashboardReportService
) {

    fun exportPdf(
        userId: Long,
        period: ReportPeriod,
        startDate: LocalDate?,
        endDate: LocalDate?
    ): ByteArray {
        val dashboard = dashboardReportService.getDashboard(userId, period, startDate, endDate)
        val out = ByteArrayOutputStream()
        val document = Document(PageSize.A4, 32f, 32f, 36f, 36f)
        PdfWriter.getInstance(document, out)
        document.open()

        val titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18f, Color(255, 107, 0))
        val subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10f, Color(90, 95, 110))
        val sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12f, Color(20, 22, 29))
        val headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, Color.WHITE)
        val bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9f, Color(30, 34, 42))

        document.add(Paragraph("FINANZA - Reporte Financiero", titleFont))
        document.add(
            Paragraph(
                "Período: ${dashboard.startDate} al ${dashboard.endDate} | Moneda base: ${dashboard.baseCurrency}",
                subtitleFont
            )
        )
        document.add(Paragraph(" "))

        document.add(Paragraph("Resumen Ejecutivo", sectionFont))
        val kpiTable = PdfPTable(2).apply {
            widthPercentage = 100f
            setSpacingBefore(6f)
            setSpacingAfter(12f)
        }
        addKpiRow(kpiTable, "Patrimonio Neto Total", "${dashboard.baseCurrency} ${dashboard.totalNetWorth.toPlainString()}", bodyFont)
        addKpiRow(kpiTable, "Saldo en Cuentas", "${dashboard.baseCurrency} ${dashboard.totalAccountsBalance.toPlainString()}", bodyFont)
        addKpiRow(kpiTable, "Saldo en Objetivos de Ahorro", "${dashboard.baseCurrency} ${dashboard.totalSavingsBalance.toPlainString()}", bodyFont)
        addKpiRow(kpiTable, "Ingresos del Período", "${dashboard.baseCurrency} ${dashboard.totalIncome.toPlainString()}", bodyFont)
        addKpiRow(kpiTable, "Gastos del Período", "${dashboard.baseCurrency} ${dashboard.totalExpense.toPlainString()}", bodyFont)
        addKpiRow(kpiTable, "Balance del Período", "${dashboard.baseCurrency} ${dashboard.periodBalance.toPlainString()}", bodyFont)
        document.add(kpiTable)

        document.add(Paragraph("Gastos por Categoría", sectionFont))
        val catTable = PdfPTable(3).apply {
            widthPercentage = 100f
            setSpacingBefore(6f)
            setSpacingAfter(12f)
            setWidths(floatArrayOf(50f, 30f, 20f))
        }
        listOf("Categoría", "Monto (${dashboard.baseCurrency})", "%").forEach { h ->
            catTable.addCell(headerCell(h, headerFont))
        }
        if (dashboard.expensesByCategory.isEmpty()) {
            catTable.addCell(PdfPCell(Phrase("Sin gastos registrados en el período", bodyFont)).apply { colspan = 3 })
        } else {
            dashboard.expensesByCategory.forEach { cat ->
                catTable.addCell(Phrase(cat.categoryName, bodyFont))
                catTable.addCell(Phrase(cat.amount.toPlainString(), bodyFont))
                catTable.addCell(Phrase("${cat.percentage.toPlainString()}%", bodyFont))
            }
        }
        document.add(catTable)

        document.add(Paragraph("Últimos Movimientos", sectionFont))
        val txTable = PdfPTable(4).apply {
            widthPercentage = 100f
            setSpacingBefore(6f)
            setWidths(floatArrayOf(22f, 20f, 36f, 22f))
        }
        listOf("Fecha", "Tipo", "Descripción", "Monto").forEach { h ->
            txTable.addCell(headerCell(h, headerFont))
        }
        val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("America/Lima"))
        if (dashboard.recentTransactions.isEmpty()) {
            txTable.addCell(PdfPCell(Phrase("Sin movimientos registrados", bodyFont)).apply { colspan = 4 })
        } else {
            dashboard.recentTransactions.forEach { tx ->
                txTable.addCell(Phrase(dateFmt.format(tx.transactionDate), bodyFont))
                txTable.addCell(Phrase(tx.typeName, bodyFont))
                txTable.addCell(Phrase(tx.description, bodyFont))
                txTable.addCell(Phrase("${tx.currency} ${tx.amount.toPlainString()}", bodyFont))
            }
        }
        document.add(txTable)

        document.close()
        return out.toByteArray()
    }

    fun exportExcel(
        userId: Long,
        period: ReportPeriod,
        startDate: LocalDate?,
        endDate: LocalDate?
    ): ByteArray {
        val dashboard = dashboardReportService.getDashboard(userId, period, startDate, endDate)
        XSSFWorkbook().use { workbook ->
            val headerStyle = workbook.createCellStyle().apply {
                fillForegroundColor = IndexedColors.ORANGE.index
                fillPattern = FillPatternType.SOLID_FOREGROUND
                val font = workbook.createFont().apply {
                    bold = true
                    color = IndexedColors.WHITE.index
                }
                setFont(font)
            }

            // Hoja 1: Resumen
            val summarySheet = workbook.createSheet("Resumen")
            val summaryRows = listOf(
                "Moneda Base" to dashboard.baseCurrency,
                "Desde" to dashboard.startDate.toString(),
                "Hasta" to dashboard.endDate.toString(),
                "Saldo en Cuentas" to dashboard.totalAccountsBalance.toPlainString(),
                "Saldo en Objetivos" to dashboard.totalSavingsBalance.toPlainString(),
                "Patrimonio Neto Total" to dashboard.totalNetWorth.toPlainString(),
                "Total Ingresos" to dashboard.totalIncome.toPlainString(),
                "Total Gastos" to dashboard.totalExpense.toPlainString(),
                "Balance del Período" to dashboard.periodBalance.toPlainString()
            )
            summaryRows.forEachIndexed { idx, (k, v) ->
                val row = summarySheet.createRow(idx)
                row.createCell(0).setCellValue(k)
                row.createCell(1).setCellValue(v)
            }

            // Hoja 2: Cuentas
            val accSheet = workbook.createSheet("Cuentas")
            val accHeader = accSheet.createRow(0)
            listOf("Nombre", "Tipo", "Institución", "Moneda", "Saldo Actual").forEachIndexed { i, title ->
                accHeader.createCell(i).apply {
                    setCellValue(title)
                    cellStyle = headerStyle
                }
            }
            dashboard.accounts.forEachIndexed { idx, acc ->
                val row = accSheet.createRow(idx + 1)
                row.createCell(0).setCellValue(acc.name)
                row.createCell(1).setCellValue(acc.accountType.name)
                row.createCell(2).setCellValue(acc.institutionName ?: "-")
                row.createCell(3).setCellValue(acc.currency)
                row.createCell(4).setCellValue(acc.currentBalance.toDouble())
            }

            // Hoja 3: Gastos por Categoría
            val catSheet = workbook.createSheet("Categorias")
            val catHeader = catSheet.createRow(0)
            listOf("Categoría", "Monto (${dashboard.baseCurrency})", "Porcentaje %", "Operaciones").forEachIndexed { i, title ->
                catHeader.createCell(i).apply {
                    setCellValue(title)
                    cellStyle = headerStyle
                }
            }
            dashboard.expensesByCategory.forEachIndexed { idx, cat ->
                val row = catSheet.createRow(idx + 1)
                row.createCell(0).setCellValue(cat.categoryName)
                row.createCell(1).setCellValue(cat.amount.toDouble())
                row.createCell(2).setCellValue(cat.percentage.toDouble())
                row.createCell(3).setCellValue(cat.transactionCount.toDouble())
            }

            // Hoja 4: Movimientos
            val txSheet = workbook.createSheet("Movimientos")
            val txHeader = txSheet.createRow(0)
            listOf("Fecha", "Tipo", "Cuenta", "Categoría", "Descripción", "Moneda", "Monto", "Estado").forEachIndexed { i, title ->
                txHeader.createCell(i).apply {
                    setCellValue(title)
                    cellStyle = headerStyle
                }
            }
            val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("America/Lima"))
            dashboard.recentTransactions.forEachIndexed { idx, tx ->
                val row = txSheet.createRow(idx + 1)
                row.createCell(0).setCellValue(dateFmt.format(tx.transactionDate))
                row.createCell(1).setCellValue(tx.typeName)
                row.createCell(2).setCellValue(tx.accountName)
                row.createCell(3).setCellValue(tx.categoryName ?: "-")
                row.createCell(4).setCellValue(tx.description)
                row.createCell(5).setCellValue(tx.currency)
                row.createCell(6).setCellValue(tx.amount.toDouble())
                row.createCell(7).setCellValue(tx.status.name)
            }

            val out = ByteArrayOutputStream()
            workbook.write(out)
            return out.toByteArray()
        }
    }

    private fun headerCell(text: String, font: Font): PdfPCell =
        PdfPCell(Phrase(text, font)).apply {
            backgroundColor = Color(20, 22, 29)
            horizontalAlignment = Element.ALIGN_LEFT
            setPadding(6f)
        }

    private fun addKpiRow(table: PdfPTable, label: String, value: String, font: Font) {
        table.addCell(PdfPCell(Phrase(label, font)).apply { setPadding(5f) })
        table.addCell(PdfPCell(Phrase(value, font)).apply {
            horizontalAlignment = Element.ALIGN_RIGHT
            setPadding(5f)
        })
    }
}
