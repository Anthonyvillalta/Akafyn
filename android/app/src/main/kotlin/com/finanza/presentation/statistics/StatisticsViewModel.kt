package com.finanza.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.usecase.financial.GetStatisticsAndExportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

data class StatisticsBundle(
    val incomeExpense: IncomeExpenseReport,
    val categories: CategoryDistribution,
    val cashFlow: CashFlowReport
)

data class StatisticsUiState(
    val selectedPeriod: ReportPeriodOption = ReportPeriodOption.THIS_MONTH,
    val granularity: String = "MONTHLY",
    val categoryFlowType: String = "EXPENSE",
    val selectedYear: Int = LocalDate.now().year,
    val isExporting: Boolean = false,
    val exportingFormat: String? = null,
    val contentState: UiState<StatisticsBundle> = UiState.Loading
)

sealed interface StatisticsEffect {
    data class OpenExportedFile(val file: File, val mimeType: String) : StatisticsEffect
    data class ShowMessage(val message: String) : StatisticsEffect
}

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statisticsUseCase: GetStatisticsAndExportUseCase,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<StatisticsEffect>()
    val effects: SharedFlow<StatisticsEffect> = _effects.asSharedFlow()

    init {
        loadAll()
        viewModelScope.launch {
            eventsBus.events.collect { loadAll() }
        }
    }

    fun selectPeriod(period: ReportPeriodOption) {
        _uiState.update { it.copy(selectedPeriod = period) }
        loadAll()
    }

    fun selectGranularity(granularity: String) {
        _uiState.update { it.copy(granularity = granularity) }
        loadAll()
    }

    fun selectCategoryFlow(flowType: String) {
        _uiState.update { it.copy(categoryFlowType = flowType) }
        loadAll()
    }

    fun selectYear(year: Int) {
        val clamped = year.coerceIn(2020, LocalDate.now().year + 1)
        if (clamped == _uiState.value.selectedYear) return
        _uiState.update { it.copy(selectedYear = clamped) }
        loadAll()
    }

    fun loadAll() {
        val s = _uiState.value
        viewModelScope.launch {
            if (s.contentState !is UiState.Success) {
                _uiState.update { it.copy(contentState = UiState.Loading) }
            }
            val incExp = statisticsUseCase.incomeExpenses(s.selectedYear, s.granularity)
            val cats = statisticsUseCase.categoryDistribution(s.categoryFlowType, s.selectedPeriod)
            val cash = statisticsUseCase.cashFlow(s.selectedPeriod)

            if (incExp is AppResult.Success && cats is AppResult.Success && cash is AppResult.Success) {
                _uiState.update {
                    it.copy(contentState = UiState.Success(StatisticsBundle(incExp.data, cats.data, cash.data)))
                }
            } else {
                val err = (incExp as? AppResult.Error)?.message
                    ?: (cats as? AppResult.Error)?.message
                    ?: (cash as? AppResult.Error)?.message
                    ?: "Error al cargar estadísticas"
                _uiState.update { it.copy(contentState = UiState.Error(err)) }
            }
        }
    }

    fun exportPdf() {
        val period = _uiState.value.selectedPeriod
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportingFormat = "PDF") }
            when (val res = statisticsUseCase.exportPdf(period)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isExporting = false, exportingFormat = null) }
                    _effects.emit(StatisticsEffect.OpenExportedFile(res.data, "application/pdf"))
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isExporting = false, exportingFormat = null) }
                    _effects.emit(StatisticsEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun exportExcel() {
        val period = _uiState.value.selectedPeriod
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportingFormat = "EXCEL") }
            when (val res = statisticsUseCase.exportExcel(period)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isExporting = false, exportingFormat = null) }
                    _effects.emit(
                        StatisticsEffect.OpenExportedFile(
                            res.data,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                    )
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isExporting = false, exportingFormat = null) }
                    _effects.emit(StatisticsEffect.ShowMessage(res.message))
                }
            }
        }
    }
}
