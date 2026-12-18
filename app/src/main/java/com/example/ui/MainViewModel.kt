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
import com.example.math.ExpressionNormalizer
import com.example.math.MathEvalException
import com.example.math.NumberDomain
import com.example.math.RationalizeEngine
import com.example.math.RationalizeResult
import com.example.math.RepeatingDecimalEngine
import com.example.math.RepeatingDecimalResult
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
    REPEATING_DECIMAL("اعشار متناوب", HistoryModule.REPEATING_DECIMAL),
    RATIONALIZE("گویا کردن مخرج", HistoryModule.RATIONALIZE),
}

enum class FractionSlot {
    NUMERATOR,
    DENOMINATOR,
}

enum class RepeatingSlot {
    INTEGER,
    NON_REPEATING,
    REPEATING,
}

enum class RationalizeSlot {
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

data class RepeatingDecimalUiState(
    val isNegative: Boolean = false,
    val integerPart: TextFieldValue = TextFieldValue("0", TextRange(1)),
    val nonRepeatingPart: TextFieldValue = TextFieldValue(""),
    val repeatingPart: TextFieldValue = TextFieldValue(""),
    val activeSlot: RepeatingSlot = RepeatingSlot.REPEATING,
    val quickNotation: TextFieldValue = TextFieldValue(""),
    val isQuickMode: Boolean = false,
    val showSteps: Boolean = false,
    val result: RepeatingDecimalResult? = null,
    val errorMessage: String? = null,
)

data class RationalizeUiState(
    val numerator: TextFieldValue = TextFieldValue(""),
    val denominator: TextFieldValue = TextFieldValue(""),
    val activeSlot: RationalizeSlot = RationalizeSlot.DENOMINATOR,
    val showSteps: Boolean = false,
    val result: RationalizeResult? = null,
    val errorMessage: String? = null,
)

class MainViewModel(
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository = SettingsRepository(),
) : ViewModel() {

    // Launches directly to EMOM Dashboard when activeModule == null
    private val _activeModule = MutableStateFlow<AppModule?>(null)
    val activeModule: StateFlow<AppModule?> = _activeModule.asStateFlow()

    private val _calcState = MutableStateFlow(CalculatorUiState())
    val calcState: StateFlow<CalculatorUiState> = _calcState.asStateFlow()

    private val _algebraState = MutableStateFlow(
        AlgebraUiState(showSteps = settingsRepository.showAlgebraSteps.value)
    )
    val algebraState: StateFlow<AlgebraUiState> = _algebraState.asStateFlow()

    private val _setsState = MutableStateFlow(SetVisualizerUiState())
    val setsState: StateFlow<SetVisualizerUiState> = _setsState.asStateFlow()

    private val _repeatingState = MutableStateFlow(
        RepeatingDecimalUiState(showSteps = settingsRepository.showRepeatingSteps.value)
    )
    val repeatingState: StateFlow<RepeatingDecimalUiState> = _repeatingState.asStateFlow()

    private val _rationalizeState = MutableStateFlow(
        RationalizeUiState(showSteps = settingsRepository.showRationalizeSteps.value)
    )
    val rationalizeState: StateFlow<RationalizeUiState> = _rationalizeState.asStateFlow()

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

    fun returnToDashboard() {
        _fractionBuilder.value = FractionBuilderState()
        _isHistoryOpen.value = false
        _activeModule.value = null
    }

    fun openHistory(filter: HistoryModule? = _activeModule.value?.historyModule) {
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
            HistoryModule.REPEATING_DECIMAL -> {
                _activeModule.value = AppModule.REPEATING_DECIMAL
                try {
                    val spec = RepeatingDecimalEngine.parseNotation(entry.expression)
                    _repeatingState.update {
                        it.copy(
                            isNegative = spec.isNegative,
                            integerPart = TextFieldValue(spec.integerPart, TextRange(spec.integerPart.length)),
                            nonRepeatingPart = TextFieldValue(spec.nonRepeatingPart, TextRange(spec.nonRepeatingPart.length)),
                            repeatingPart = TextFieldValue(spec.repeatingPart, TextRange(spec.repeatingPart.length)),
                            isQuickMode = false,
                            errorMessage = null,
                        )
                    }
                    convertRepeatingDecimal()
                } catch (_: Exception) {
                    _repeatingState.update {
                        it.copy(
                            quickNotation = TextFieldValue(entry.expression, endCursor),
                            isQuickMode = true,
                            errorMessage = null,
                        )
                    }
                    convertRepeatingDecimal()
                }
            }
            HistoryModule.RATIONALIZE -> {
                _activeModule.value = AppModule.RATIONALIZE
                val parts = entry.expression.split(" ÷ ", " / ").takeIf { it.size == 2 }
                if (parts != null) {
                    val n = parts[0].trim().removeSurroundingParensIfBalanced()
                    val d = parts[1].trim().removeSurroundingParensIfBalanced()
                    _rationalizeState.update {
                        it.copy(
                            numerator = TextFieldValue(n, TextRange(n.length)),
                            denominator = TextFieldValue(d, TextRange(d.length)),
                            activeSlot = RationalizeSlot.DENOMINATOR,
                            errorMessage = null,
                        )
                    }
                }
                rationalizeDenominator()
            }
        }
    }

    private fun String.removeSurroundingParensIfBalanced(): String {
        if (!startsWith("(") || !endsWith(")")) return this
        var depth = 0
        for (i in indices) {
            when (this[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0 && i < lastIndex) return this
                }
            }
        }
        return if (depth == 0) substring(1, lastIndex) else this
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
        val cursor = template.length - 1
        _setsState.update {
            it.copy(
                input = TextFieldValue(template, TextRange(cursor)),
                errorMessage = null,
            )
        }
    }

    // --- Repeating Decimal to Fraction Controls ---

    fun toggleRepeatingNegative() {
        _repeatingState.update { it.copy(isNegative = !it.isNegative, errorMessage = null) }
        if (_repeatingState.value.result != null && _repeatingState.value.repeatingPart.text.isNotBlank()) {
            convertRepeatingDecimal()
        }
    }

    fun setRepeatingSlot(slot: RepeatingSlot) {
        _repeatingState.update { it.copy(activeSlot = slot, isQuickMode = false, errorMessage = null) }
    }

    fun cycleRepeatingSlot() {
        val next = when (_repeatingState.value.activeSlot) {
            RepeatingSlot.INTEGER -> RepeatingSlot.NON_REPEATING
            RepeatingSlot.NON_REPEATING -> RepeatingSlot.REPEATING
            RepeatingSlot.REPEATING -> RepeatingSlot.INTEGER
        }
        setRepeatingSlot(next)
    }

    fun setRepeatingQuickMode(enabled: Boolean) {
        _repeatingState.update { it.copy(isQuickMode = enabled, errorMessage = null) }
    }

    fun updateRepeatingInteger(value: TextFieldValue) {
        val cleaned = filterDigitsOnly(value)
        _repeatingState.update {
            it.copy(
                integerPart = cleaned,
                activeSlot = RepeatingSlot.INTEGER,
                isQuickMode = false,
                errorMessage = null,
            )
        }
    }

    fun updateRepeatingNonRep(value: TextFieldValue) {
        val cleaned = filterDigitsOnly(value)
        _repeatingState.update {
            it.copy(
                nonRepeatingPart = cleaned,
                activeSlot = RepeatingSlot.NON_REPEATING,
                isQuickMode = false,
                errorMessage = null,
            )
        }
    }

    fun updateRepeatingRep(value: TextFieldValue) {
        val cleaned = filterDigitsOnly(value)
        _repeatingState.update {
            it.copy(
                repeatingPart = cleaned,
                activeSlot = RepeatingSlot.REPEATING,
                isQuickMode = false,
                errorMessage = null,
            )
        }
    }

    fun updateRepeatingQuickNotation(value: TextFieldValue) {
        _repeatingState.update { it.copy(quickNotation = value, isQuickMode = true, errorMessage = null) }
    }

    fun loadRepeatingExample(isNegative: Boolean, intPart: String, nonRep: String, rep: String) {
        _repeatingState.update {
            it.copy(
                isNegative = isNegative,
                integerPart = TextFieldValue(intPart, TextRange(intPart.length)),
                nonRepeatingPart = TextFieldValue(nonRep, TextRange(nonRep.length)),
                repeatingPart = TextFieldValue(rep, TextRange(rep.length)),
                activeSlot = RepeatingSlot.REPEATING,
                isQuickMode = false,
                errorMessage = null,
            )
        }
        convertRepeatingDecimal()
    }

    fun setShowRepeatingSteps(enabled: Boolean) {
        settingsRepository.setShowRepeatingSteps(enabled)
        val current = _repeatingState.value
        if (!enabled) {
            _repeatingState.update {
                it.copy(
                    showSteps = false,
                    result = it.result?.copy(steps = emptyList()),
                )
            }
            return
        }
        _repeatingState.update { it.copy(showSteps = true) }
        if (current.result != null) {
            convertRepeatingDecimal(saveHistory = false)
        }
    }

    fun convertRepeatingDecimal(saveHistory: Boolean = true) {
        val state = _repeatingState.value
        try {
            val res = if (state.isQuickMode) {
                RepeatingDecimalEngine.parseAndConvert(
                    rawInput = state.quickNotation.text,
                    includeSteps = state.showSteps,
                )
            } else {
                RepeatingDecimalEngine.convert(
                    isNegative = state.isNegative,
                    integerPart = state.integerPart.text,
                    nonRepeatingPart = state.nonRepeatingPart.text,
                    repeatingPart = state.repeatingPart.text,
                    includeSteps = state.showSteps,
                )
            }
            _repeatingState.update { it.copy(result = res, errorMessage = null) }
            if (saveHistory) {
                viewModelScope.launch {
                    historyRepository.saveEntry(
                        HistoryModule.REPEATING_DECIMAL,
                        res.canonicalInput,
                        res.simplifiedText,
                    )
                }
            }
        } catch (e: MathEvalException) {
            _repeatingState.update { it.copy(errorMessage = e.persianMessage) }
        } catch (_: Exception) {
            _repeatingState.update { it.copy(errorMessage = "خطا در تبدیل عدد اعشاری متناوب.") }
        }
    }

    private fun filterDigitsOnly(value: TextFieldValue): TextFieldValue {
        val norm = ExpressionNormalizer.normalize(value.text).filter { it.isDigit() }
        val clampedCursor = value.selection.end.coerceIn(0, norm.length)
        return TextFieldValue(norm, TextRange(clampedCursor))
    }

    // --- Rationalize Denominator Controls ---

    fun setRationalizeSlot(slot: RationalizeSlot) {
        _rationalizeState.update { it.copy(activeSlot = slot, errorMessage = null) }
    }

    fun toggleRationalizeSlot() {
        val next = if (_rationalizeState.value.activeSlot == RationalizeSlot.NUMERATOR) {
            RationalizeSlot.DENOMINATOR
        } else {
            RationalizeSlot.NUMERATOR
        }
        setRationalizeSlot(next)
    }

    fun updateRationalizeNumerator(value: TextFieldValue) {
        _rationalizeState.update {
            it.copy(numerator = value, activeSlot = RationalizeSlot.NUMERATOR, errorMessage = null)
        }
    }

    fun updateRationalizeDenominator(value: TextFieldValue) {
        _rationalizeState.update {
            it.copy(denominator = value, activeSlot = RationalizeSlot.DENOMINATOR, errorMessage = null)
        }
    }

    fun loadRationalizeExample(num: String, den: String) {
        _rationalizeState.update {
            it.copy(
                numerator = TextFieldValue(num, TextRange(num.length)),
                denominator = TextFieldValue(den, TextRange(den.length)),
                activeSlot = RationalizeSlot.DENOMINATOR,
                errorMessage = null,
            )
        }
        rationalizeDenominator()
    }

    fun setShowRationalizeSteps(enabled: Boolean) {
        settingsRepository.setShowRationalizeSteps(enabled)
        val current = _rationalizeState.value
        if (!enabled) {
            _rationalizeState.update {
                it.copy(
                    showSteps = false,
                    result = it.result?.copy(steps = emptyList()),
                )
            }
            return
        }
        _rationalizeState.update { it.copy(showSteps = true) }
        if (current.result != null &&
            current.numerator.text.isNotBlank() &&
            current.denominator.text.isNotBlank()
        ) {
            rationalizeDenominator(saveHistory = false)
        }
    }

    fun rationalizeDenominator(saveHistory: Boolean = true) {
        val state = _rationalizeState.value
        try {
            val res = RationalizeEngine.rationalize(
                numeratorRaw = state.numerator.text,
                denominatorRaw = state.denominator.text,
                includeSteps = state.showSteps,
            )
            _rationalizeState.update { it.copy(result = res, errorMessage = null) }
            if (saveHistory) {
                val nDisp = if (res.numeratorInput.any { it == '+' || it == '-' || it == '/' }) {
                    "(${res.numeratorInput})"
                } else res.numeratorInput
                val dDisp = if (res.denominatorInput.any { it == '+' || it == '-' || it == '/' }) {
                    "(${res.denominatorInput})"
                } else res.denominatorInput
                viewModelScope.launch {
                    historyRepository.saveEntry(
                        HistoryModule.RATIONALIZE,
                        "$nDisp / $dDisp",
                        res.finalText,
                    )
                }
            }
        } catch (e: MathEvalException) {
            _rationalizeState.update { it.copy(errorMessage = e.persianMessage) }
        } catch (_: Exception) {
            _rationalizeState.update { it.copy(errorMessage = "خطا در گویا کردن مخرج کسر.") }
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
        val mod = _activeModule.value
        if (mod == AppModule.REPEATING_DECIMAL && !_fractionBuilder.value.isOpen && !_repeatingState.value.isQuickMode) {
            if (text == "−" || text == "-") {
                toggleRepeatingNegative()
                return
            }
            val digitsOnly = ExpressionNormalizer.normalize(text).filter { it.isDigit() }
            if (digitsOnly.isEmpty()) return
            insertTextInActiveTarget(digitsOnly, cursorBackOffset)
            return
        }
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
            AppModule.REPEATING_DECIMAL -> _repeatingState.update {
                it.copy(
                    isNegative = false,
                    integerPart = TextFieldValue("0", TextRange(1)),
                    nonRepeatingPart = TextFieldValue(""),
                    repeatingPart = TextFieldValue(""),
                    quickNotation = TextFieldValue(""),
                    activeSlot = RepeatingSlot.REPEATING,
                    result = null,
                    errorMessage = null,
                )
            }
            AppModule.RATIONALIZE -> _rationalizeState.update {
                it.copy(
                    numerator = TextFieldValue(""),
                    denominator = TextFieldValue(""),
                    activeSlot = RationalizeSlot.DENOMINATOR,
                    result = null,
                    errorMessage = null,
                )
            }
            null -> {}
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
            AppModule.REPEATING_DECIMAL -> _repeatingState.update { st ->
                if (st.isQuickMode) {
                    st.copy(quickNotation = transform(st.quickNotation), errorMessage = null)
                } else {
                    when (st.activeSlot) {
                        RepeatingSlot.INTEGER -> st.copy(integerPart = transform(st.integerPart), errorMessage = null)
                        RepeatingSlot.NON_REPEATING -> st.copy(nonRepeatingPart = transform(st.nonRepeatingPart), errorMessage = null)
                        RepeatingSlot.REPEATING -> st.copy(repeatingPart = transform(st.repeatingPart), errorMessage = null)
                    }
                }
            }
            AppModule.RATIONALIZE -> _rationalizeState.update { st ->
                when (st.activeSlot) {
                    RationalizeSlot.NUMERATOR -> st.copy(numerator = transform(st.numerator), errorMessage = null)
                    RationalizeSlot.DENOMINATOR -> st.copy(denominator = transform(st.denominator), errorMessage = null)
                }
            }
            null -> {}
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
