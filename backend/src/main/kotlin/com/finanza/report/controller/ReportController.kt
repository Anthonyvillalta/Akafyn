package com.finanza.report.controller

import com.finanza.category.entity.FlowType
import com.finanza.common.response.ApiResponse
import com.finanza.common.util.ReportPeriod
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.report.dto.CashFlowReportDto
import com.finanza.report.dto.CategoryDistributionDto
import com.finanza.report.dto.DashboardSummaryDto
import com.finanza.report.dto.FinancialCalendarProjectionDto
import com.finanza.report.dto.IncomeExpenseReportDto
import com.finanza.report.dto.MonthlyInsightsDto
import com.finanza.report.service.DashboardReportService
import com.finanza.report.service.FinancialInsightsService
import com.finanza.report.service.ReportExportService
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports & Dashboard", description = "Dashboard financiero dinámico, estadísticas y exportación PDF/Excel")
class ReportController(
    private val dashboardReportService: DashboardReportService,
    private val reportExportService: ReportExportService,
    private val financialInsightsService: FinancialInsightsService,
    private val recurringAutoExecutionService: RecurringAutoExecutionService
) {

    @GetMapping("/dashboard")
    @Operation(summary = "Obtener resumen completo del dashboard financiero")
    fun getDashboard(
        @RequestParam(defaultValue = "THIS_MONTH") period: ReportPeriod,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate?
    ): ApiResponse<DashboardSummaryDto> {
        val userId = SecurityUtils.currentUserId()
        recurringAutoExecutionService.processDueForUser(userId)
        return ApiResponse.ok(
            dashboardReportService.getDashboard(userId, period, startDate, endDate),
            "Dashboard financiero obtenido"
        )
    }

    @GetMapping("/income-expenses")
    @Operation(summary = "Comparación mensual o anual de ingresos y gastos")
    fun getIncomeExpenses(
        @RequestParam(required = false) year: Int?,
        @RequestParam(defaultValue = "MONTHLY") granularity: String
    ): ApiResponse<IncomeExpenseReportDto> {
        val targetYear = year ?: LocalDate.now().year
        return ApiResponse.ok(
            dashboardReportService.getIncomeExpensesReport(SecurityUtils.currentUserId(), targetYear, granularity),
            "Reporte de ingresos y gastos obtenido"
        )
    }

    @GetMapping("/categories")
    @Operation(summary = "Distribución por categoría para ingresos o gastos")
    fun getCategoryDistribution(
        @RequestParam(defaultValue = "EXPENSE") flowType: FlowType,
        @RequestParam(defaultValue = "THIS_MONTH") period: ReportPeriod,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate?
    ): ApiResponse<CategoryDistributionDto> = ApiResponse.ok(
        dashboardReportService.getCategoryDistribution(
            SecurityUtils.currentUserId(), flowType, period, startDate, endDate
        ),
        "Distribución por categorías obtenida"
    )

    @GetMapping("/cash-flow")
    @Operation(summary = "Flujo de efectivo y evolución del saldo")
    fun getCashFlow(
        @RequestParam(defaultValue = "THIS_MONTH") period: ReportPeriod,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate?
    ): ApiResponse<CashFlowReportDto> = ApiResponse.ok(
        dashboardReportService.getCashFlow(SecurityUtils.currentUserId(), period, startDate, endDate),
        "Flujo de efectivo obtenido"
    )

    @GetMapping("/calendar-projection")
    @Operation(summary = "Calendario financiero unificado, saldo libre para gastar y proyección a 30/60 días")
    fun getCalendarProjection(
        @RequestParam(defaultValue = "30") days: Int
    ): ApiResponse<FinancialCalendarProjectionDto> {
        val userId = SecurityUtils.currentUserId()
        recurringAutoExecutionService.processDueForUser(userId)
        return ApiResponse.ok(
            financialInsightsService.getCalendarProjection(userId, days),
            "Proyección financiera obtenida"
        )
    }

    @GetMapping("/monthly-insights")
    @Operation(summary = "Resumen mensual inteligente, score de salud financiera y radar de gastos hormiga")
    fun getMonthlyInsights(
        @RequestParam(required = false) year: Int?,
        @RequestParam(required = false) month: Int?
    ): ApiResponse<MonthlyInsightsDto> = ApiResponse.ok(
        financialInsightsService.getMonthlyInsights(SecurityUtils.currentUserId(), year, month),
        "Insights mensuales obtenidos"
    )

    @GetMapping("/export/pdf", produces = [MediaType.APPLICATION_PDF_VALUE])
    @Operation(summary = "Exportar reporte financiero en PDF")
    fun exportPdf(
        @RequestParam(defaultValue = "THIS_MONTH") period: ReportPeriod,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate?
    ): ResponseEntity<ByteArray> {
        val bytes = reportExportService.exportPdf(SecurityUtils.currentUserId(), period, startDate, endDate)
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=finanza_reporte.pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(bytes)
    }

    @GetMapping(
        "/export/excel",
        produces = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"]
    )
    @Operation(summary = "Exportar reporte financiero en Excel (.xlsx)")
    fun exportExcel(
        @RequestParam(defaultValue = "THIS_MONTH") period: ReportPeriod,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate?
    ): ResponseEntity<ByteArray> {
        val bytes = reportExportService.exportExcel(SecurityUtils.currentUserId(), period, startDate, endDate)
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=finanza_reporte.xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(bytes)
    }
}
