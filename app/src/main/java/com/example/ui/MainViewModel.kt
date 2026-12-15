package com.example.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryEntry
import com.example.data.HistoryModule
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.math.AlgebraMode
import com.example.math.AlgebraResult
import com.example.math.AlgebraSolutionStep
import com.example.math.AlgebraSolverEngine
import com.example.math.CalcDisplayMode
import com.example.math.CalculatorEngine
import com.example.math.CalculatorResult
import com.example.math.MathEvalException
import com.example.math.NumberDomain
import com.example.math.SetVisualizerEngine
import com.example.math.SetVisualizerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppModule(val title: String, val historyModule: HistoryModule) {
    CALCULATOR("ماشین‌حساب", HistoryModule.CALCULATOR),
    ALGEBRA("حل معادله", HistoryModule.ALGEBRA),
    SETS("مجموعه‌ها", HistoryModule.SET_VISUALIZER),
}

enum class FractionSlot {
    NUMERATOR,
    DENOMINATOR,
}

data class FractionBuilderState(
    val isOpen: Boolean = false,
    val activeSlot: FractionSlot = FractionSlot.NUMERATOR,
    val numerator: TextFieldValue = TextFieldValue(""),
    val denominator: TextFieldValue = TextFieldValue(""),
)

data class CalculatorUiState(
    val input: TextFieldValue = TextFieldValue(""),
    val displayMode: CalcDisplayMode = CalcDisplayMode.FRACTION,
    val result: CalculatorResult? = null,
    val errorMessage: String? = null,
)

data class AlgebraUiState(
    val input: TextFieldValue = TextFieldValue(""),
    val mode: AlgebraMode = AlgebraMode.AUTO,
    val showSteps: Boolean = false,
    val result: AlgebraResult? = null,
    val steps: List<AlgebraSolutionStep> = emptyList(),
    val errorMessage: String? = null,
)

data class SetVisualizerUiState(
    val input: TextFieldValue = TextFieldValue(""),
    val selectedDomain: NumberDomain = NumberDomain.REAL,
    val result: SetVisualizerResult? = null,
    val errorMessage: String? = null,
)

class MainViewModel(
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository = SettingsRepository(),
) : ViewModel() {

    private val _activeModule = MutableStateFlow(AppModule.CALCULATOR)
    val activeModule: StateFlow<AppModule> = _activeModule.asStateFlow()

    private val _calcState = MutableStateFlow(CalculatorUiState())
    val calcState: StateFlow<CalculatorUiState> = _calcState.asStateFlow()

    private val _algebraState = MutableStateFlow(
        AlgebraUiState(showSteps = settingsRepository.showAlgebraSteps.value)
    )
    val algebraState: StateFlow<AlgebraUiState> = _algebraState.asStateFlow()

    private val _setsState = MutableStateFlow(SetVisualizerUiState())
    val setsState: StateFlow<SetVisualizerUiState> = _setsState.asStateFlow()

    private val _fractionBuilder = MutableStateFlow(FractionBuilderState())
    val fractionBuilder: StateFlow<FractionBuilderState> = _fractionBuilder.asStateFlow()

    private val _isHistoryOpen = MutableStateFlow(false)
    val isHistoryOpen: StateFlow<Boolean> = _isHistoryOpen.asStateFlow()

    private val _historyFilter = MutableStateFlow<HistoryModule?>(null)
    val historyFilter: StateFlow<HistoryModule?> = _historyFilter.asStateFlow()

    val allHistory: StateFlow<List<HistoryEntry>> = historyRepository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectModule(module: AppModule) {
        _fractionBuilder.value = FractionBuilderState()
        _activeModule.value = module
    }

    fun openHistory(filter: HistoryModule? = _activeModule.value.historyModule) {
        _historyFilter.value = filter
        _isHistoryOpen.value = true
    }

    fun closeHistory() {
        _isHistoryOpen.value = false
    }

    fun setHistoryFilter(filter: HistoryModule?) {
        _historyFilter.value = filter
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteEntry(id)
        }
    }

    fun clearHistory(module: HistoryModule? = null) {
        viewModelScope.launch {
            if (module == null) historyRepository.clearAll()
            else historyRepository.clearModule(module)
        }
    }

    fun reuseHistoryEntry(entry: HistoryEntry) {
        _isHistoryOpen.value = false
        _fractionBuilder.value = FractionBuilderState()
        val endCursor = TextRange(entry.expression.length)
        when (entry.historyModule) {
            HistoryModule.CALCULATOR -> {
                _activeModule.value = AppModule.CALCULATOR
                _calcState.update { it.copy(input = TextFieldValue(entry.expression, endCursor), errorMessage = null) }
                evaluateCalculator()
            }
            HistoryModule.ALGEBRA -> {
                _activeModule.value = AppModule.ALGEBRA
                _algebraState.update { it.copy(input = TextFieldValue(entry.expression, endCursor), errorMessage = null) }
                solveAlgebra()
            }
            HistoryModule.SET_VISUALIZER -> {
                _activeModule.value = AppModule.SETS
                _setsState.update { it.copy(input = TextFieldValue(entry.expression, endCursor), errorMessage = null) }
                visualizeSet()
            }
        }
    }

    // --- Direct Field Updates (when user taps cursor or selects text) ---

    fun updateCalcInput(value: TextFieldValue) {
        _calcState.update { it.copy(input = value, errorMessage = null) }
    }

    fun updateAlgebraInput(value: TextFieldValue) {
        _algebraState.update { it.copy(input = value, errorMessage = null) }
    }

    fun updateSetsInput(value: TextFieldValue) {
        _setsState.update { it.copy(input = value, errorMessage = null) }
    }

    fun setCalcDisplayMode(mode: CalcDisplayMode) {
        _calcState.update { it.copy(displayMode = mode) }
    }

    fun setAlgebraMode(mode: AlgebraMode) {
        val current = _algebraState.value
        _algebraState.update { it.copy(mode = mode, errorMessage = null) }
        if (current.result != null && current.input.text.isNotBlank()) {
            solveAlgebra()
        }
    }

    fun setShowAlgebraSteps(enabled: Boolean) {
        settingsRepository.setShowAlgebraSteps(enabled)
        val current = _algebraState.value
        if (!enabled) {
            _algebraState.update { it.copy(showSteps = false, steps = emptyList()) }
            return
        }
        if (current.input.text.isNotBlank() && current.result != null) {
            try {
                val response = AlgebraSolverEngine.solveWithSteps(
                    rawInput = current.input.text.trim(),
                    mode = current.mode,
                    includeSteps = true,
                )
                _algebraState.update {
                    it.copy(
                        showSteps = true,
                        result = response.result,
                        steps = response.steps,
                        errorMessage = null,
                    )
                }
            } catch (_: Exception) {
                _algebraState.update { it.copy(showSteps = true) }
            }
        } else {
            _algebraState.update { it.copy(showSteps = true) }
        }
    }

    fun selectSetDomain(domain: NumberDomain) {
        _setsState.update { it.copy(selectedDomain = domain) }
    }

    fun insertSetTemplateForDomain(domain: NumberDomain) {
        selectSetDomain(domain)
        val template = "A = {x ∈ ${domain.symbol} | }"
        // Place cursor right before '}'
        val cursor = template.length - 1
        _setsState.update {
            it.copy(
                input = TextFieldValue(template, TextRange(cursor)),
                errorMessage = null,
            )
        }
    }

    // --- Fraction Builder ---

    fun openFractionBuilder() {
        _fractionBuilder.value = FractionBuilderState(isOpen = true, activeSlot = FractionSlot.NUMERATOR)
    }

    fun closeFractionBuilder() {
        _fractionBuilder.value = FractionBuilderState(isOpen = false)
    }

    fun setFractionSlot(slot: FractionSlot) {
        _fractionBuilder.update { it.copy(activeSlot = slot) }
    }

    fun updateFractionNumerator(value: TextFieldValue) {
        _fractionBuilder.update { it.copy(numerator = value, activeSlot = FractionSlot.NUMERATOR) }
    }

    fun updateFractionDenominator(value: TextFieldValue) {
        _fractionBuilder.update { it.copy(denominator = value, activeSlot = FractionSlot.DENOMINATOR) }
    }

    fun commitFractionBuilder() {
        val fb = _fractionBuilder.value
        val num = fb.numerator.text.trim()
        val den = fb.denominator.text.trim()
        if (num.isEmpty() || den.isEmpty()) return
        val formattedNum = if (needsFractionParens(num)) "($num)" else num
        val formattedDen = if (needsFractionParens(den)) "($den)" else den
        val fractionStr = "$formattedNum/$formattedDen"
        _fractionBuilder.value = FractionBuilderState(isOpen = false)
        insertTextInActiveTarget(fractionStr, cursorOffsetFromEnd = 0)
    }

    private fun needsFractionParens(s: String): Boolean {
        if (s.all { it.isDigit() || it == '.' || it.isLetter() }) return false
        if (s.startsWith("(") && s.endsWith(")")) return false
        return true
    }

    // --- Custom Keyboard Actions (Cursor-aware) ---

    fun onKeyInsert(text: String, cursorBackOffset: Int = 0) {
        insertTextInActiveTarget(text, cursorBackOffset)
    }

    fun onWrapAbs() {
        transformActiveField { tf ->
            val start = minOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            val end = maxOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            if (start == end) {
                val nextText = tf.text.substring(0, start) + "||" + tf.text.substring(end)
                TextFieldValue(nextText, TextRange(start + 1))
            } else {
                val selected = tf.text.substring(start, end)
                val nextText = tf.text.substring(0, start) + "|$selected|" + tf.text.substring(end)
                TextFieldValue(nextText, TextRange(start + selected.length + 2))
            }
        }
    }

    fun onBackspace() {
        transformActiveField { tf ->
            val start = minOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            val end = maxOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            when {
                start != end -> {
                    val nextText = tf.text.removeRange(start, end)
                    TextFieldValue(nextText, TextRange(start))
                }
                start > 0 -> {
                    val nextText = tf.text.removeRange(start - 1, start)
                    TextFieldValue(nextText, TextRange(start - 1))
                }
                else -> tf
            }
        }
    }

    fun onClearActive() {
        if (_fractionBuilder.value.isOpen) {
            _fractionBuilder.update {
                when (it.activeSlot) {
                    FractionSlot.NUMERATOR -> it.copy(numerator = TextFieldValue(""))
                    FractionSlot.DENOMINATOR -> it.copy(denominator = TextFieldValue(""))
                }
            }
            return
        }
        when (_activeModule.value) {
            AppModule.CALCULATOR -> _calcState.update {
                it.copy(input = TextFieldValue(""), result = null, errorMessage = null)
            }
            AppModule.ALGEBRA -> _algebraState.update {
                it.copy(input = TextFieldValue(""), result = null, steps = emptyList(), errorMessage = null)
            }
            AppModule.SETS -> _setsState.update {
                it.copy(input = TextFieldValue(""), result = null, errorMessage = null)
            }
        }
    }

    fun onMoveCursor(delta: Int) {
        transformActiveField { tf ->
            val cur = tf.selection.end.coerceIn(0, tf.text.length)
            val next = (cur + delta).coerceIn(0, tf.text.length)
            tf.copy(selection = TextRange(next))
        }
    }

    private fun insertTextInActiveTarget(insert: String, cursorOffsetFromEnd: Int) {
        transformActiveField { tf ->
            val start = minOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            val end = maxOf(tf.selection.start, tf.selection.end).coerceIn(0, tf.text.length)
            val nextText = tf.text.substring(0, start) + insert + tf.text.substring(end)
            val newCursor = (start + insert.length - cursorOffsetFromEnd).coerceIn(0, nextText.length)
            TextFieldValue(nextText, TextRange(newCursor))
        }
    }

    private fun transformActiveField(transform: (TextFieldValue) -> TextFieldValue) {
        val fb = _fractionBuilder.value
        if (fb.isOpen) {
            _fractionBuilder.update {
                when (it.activeSlot) {
                    FractionSlot.NUMERATOR -> it.copy(numerator = transform(it.numerator))
                    FractionSlot.DENOMINATOR -> it.copy(denominator = transform(it.denominator))
                }
            }
            return
        }
        when (_activeModule.value) {
            AppModule.CALCULATOR -> _calcState.update {
                it.copy(input = transform(it.input), errorMessage = null)
            }
            AppModule.ALGEBRA -> _algebraState.update {
                it.copy(input = transform(it.input), errorMessage = null)
            }
            AppModule.SETS -> _setsState.update {
                it.copy(input = transform(it.input), errorMessage = null)
            }
        }
    }

    // --- Execution / Solving ---

    fun evaluateCalculator() {
        val expr = _calcState.value.input.text.trim()
        try {
            val res = CalculatorEngine.evaluate(expr)
            _calcState.update { state ->
                val nextMode = if (res.shouldDefaultScientific && state.displayMode == CalcDisplayMode.FRACTION) {
                    CalcDisplayMode.SCIENTIFIC
                } else {
                    state.displayMode
                }
                state.copy(result = res, displayMode = nextMode, errorMessage = null)
            }
            val displayAns = res.displayFor(_calcState.value.displayMode)
            viewModelScope.launch {
                historyRepository.saveEntry(HistoryModule.CALCULATOR, expr, displayAns)
            }
        } catch (e: MathEvalException) {
            _calcState.update { it.copy(errorMessage = e.persianMessage) }
        } catch (_: Exception) {
            _calcState.update { it.copy(errorMessage = "خطا در محاسبه عبارت.") }
        }
    }

    fun solveAlgebra() {
        val state = _algebraState.value
        val expr = state.input.text.trim()
        try {
            val response = AlgebraSolverEngine.solveWithSteps(
                rawInput = expr,
                mode = state.mode,
                includeSteps = state.showSteps,
            )
            _algebraState.update {
                it.copy(
                    result = response.result,
                    steps = response.steps,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                historyRepository.saveEntry(HistoryModule.ALGEBRA, expr, response.result.formatDisplay())
            }
        } catch (e: MathEvalException) {
            _algebraState.update { it.copy(errorMessage = e.persianMessage) }
        } catch (_: Exception) {
            _algebraState.update { it.copy(errorMessage = "خطا در حل معادله.") }
        }
    }

    fun visualizeSet() {
        val expr = _setsState.value.input.text.trim()
        try {
            val res = SetVisualizerEngine.evaluate(expr)
            _setsState.update {
                it.copy(
                    result = res,
                    selectedDomain = res.domain,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                historyRepository.saveEntry(HistoryModule.SET_VISUALIZER, expr, res.displayResult)
            }
        } catch (e: MathEvalException) {
            _setsState.update { it.copy(errorMessage = e.persianMessage) }
        } catch (_: Exception) {
            _setsState.update { it.copy(errorMessage = "خطا در تحلیل مجموعه.") }
        }
    }

    class Factory(
        private val repository: HistoryRepository,
        private val settingsRepository: SettingsRepository = SettingsRepository(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsRepository) as T
        }
    }
}
