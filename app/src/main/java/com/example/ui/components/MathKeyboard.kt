package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppModule
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedBorder
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceKey
import com.example.ui.theme.DarkSurfaceKeyOperator
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

private enum class KeyStyle {
    DIGIT,
    OPERATOR,
    SYMBOL,
    CONTROL,
    PRIMARY_ACTION,
}

@Composable
fun MathKeyboard(
    module: AppModule,
    onInsert: (text: String, cursorBackOffset: Int) -> Unit,
    onWrapAbs: () -> Unit,
    onOpenFractionBuilder: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onPrimaryAction: () -> Unit,
    onSwitchSlot: () -> Unit = {},
    repeatingQuickMode: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showMoreSetSymbols by remember(module) { mutableStateOf(false) }
    val symHeight = if (compact) 30.dp else 36.dp
    val numHeight = if (compact) 34.dp else 40.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("math_keyboard"),
        color = PureBlack,
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        // Keep keypad geometry LTR for natural numeric/math grid layout, while labels remain crisp
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // 1. Editing & Navigation Control Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconKeyButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.key_cursor_left),
                        onClick = { onMoveCursor(-1) },
                        height = symHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_cursor_left"),
                    )
                    IconKeyButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.key_cursor_right),
                        onClick = { onMoveCursor(1) },
                        height = symHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_cursor_right"),
                    )
                    when (module) {
                        AppModule.CALCULATOR -> {
                            TextKeyButton(
                                label = "□/□",
                                style = KeyStyle.SYMBOL,
                                onClick = onOpenFractionBuilder,
                                height = symHeight,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("key_fraction_template"),
                            )
                        }
                        AppModule.ALGEBRA, AppModule.SETS -> {
                            TextKeyButton(
                                label = "□/□",
                                style = KeyStyle.SYMBOL,
                                onClick = onOpenFractionBuilder,
                                height = symHeight,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("key_fraction_template"),
                            )
                            IconKeyButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDescription = stringResource(R.string.algebra_new_line),
                                onClick = { onInsert("\n", 0) },
                                height = symHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_newline"),
                            )
                        }
                        AppModule.REPEATING_DECIMAL -> {
                            if (!repeatingQuickMode) {
                                TextKeyButton(
                                    label = stringResource(R.string.repeating_next_slot),
                                    style = KeyStyle.OPERATOR,
                                    isPersianText = true,
                                    onClick = onSwitchSlot,
                                    height = symHeight,
                                    modifier = Modifier
                                        .weight(1.55f)
                                        .testTag("key_repeating_next"),
                                )
                            }
                        }
                        AppModule.RATIONALIZE -> {
                            TextKeyButton(
                                label = "صورت / مخرج",
                                style = KeyStyle.OPERATOR,
                                isPersianText = true,
                                onClick = onSwitchSlot,
                                height = symHeight,
                                modifier = Modifier
                                    .weight(1.65f)
                                    .testTag("key_rationalize_switch"),
                            )
                        }
                    }
                    IconKeyButton(
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = stringResource(R.string.key_backspace),
                        onClick = onBackspace,
                        height = symHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_backspace"),
                    )
                    TextKeyButton(
                        label = "C",
                        style = KeyStyle.CONTROL,
                        onClick = onClear,
                        height = symHeight,
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("key_clear"),
                    )
                }

                // 2. Module-Specific Function / Symbol Rows
                when (module) {
                    AppModule.CALCULATOR -> CalculatorSymbolRows(
                        symHeight = symHeight,
                        onInsert = onInsert,
                        onWrapAbs = onWrapAbs,
                    )
                    AppModule.ALGEBRA -> AlgebraSymbolRows(
                        symHeight = symHeight,
                        onInsert = onInsert,
                        onWrapAbs = onWrapAbs,
                    )
                    AppModule.SETS -> SetsSymbolRows(
                        symHeight = symHeight,
                        showMore = showMoreSetSymbols,
                        onToggleMore = { showMoreSetSymbols = !showMoreSetSymbols },
                        onInsert = onInsert,
                        onWrapAbs = onWrapAbs,
                    )
                    AppModule.REPEATING_DECIMAL -> RepeatingSymbolRows(
                        symHeight = symHeight,
                        isQuickMode = repeatingQuickMode,
                        onInsert = onInsert,
                        onSwitchSlot = onSwitchSlot,
                    )
                    AppModule.RATIONALIZE -> RationalizeSymbolRows(
                        symHeight = symHeight,
                        onInsert = onInsert,
                        onOpenFractionBuilder = onOpenFractionBuilder,
                    )
                }

                // 3. Core Numeric & Arithmetic Pad
                val primaryLabel = when (module) {
                    AppModule.CALCULATOR -> "="
                    AppModule.ALGEBRA -> stringResource(R.string.action_solve)
                    AppModule.SETS -> stringResource(R.string.action_visualize)
                    AppModule.REPEATING_DECIMAL -> stringResource(R.string.action_convert)
                    AppModule.RATIONALIZE -> stringResource(R.string.action_rationalize)
                }
                val primaryTestTag = when (module) {
                    AppModule.CALCULATOR -> "key_calculate"
                    AppModule.ALGEBRA -> "key_solve"
                    AppModule.SETS -> "key_visualize"
                    AppModule.REPEATING_DECIMAL -> "key_convert"
                    AppModule.RATIONALIZE -> "key_rationalize"
                }

                NumericArithmeticPad(
                    module = module,
                    numHeight = numHeight,
                    primaryLabel = primaryLabel,
                    primaryTestTag = primaryTestTag,
                    onInsert = onInsert,
                    onPrimaryAction = onPrimaryAction,
                )
            }
        }
    }
}

@Composable
private fun CalculatorSymbolRows(
    symHeight: Dp,
    onInsert: (String, Int) -> Unit,
    onWrapAbs: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("x²", "^2", 0, onInsert, Modifier.weight(1f), "key_sq", height = symHeight)
            SymbolKey("xⁿ", "^()", 1, onInsert, Modifier.weight(1f), "key_pow", height = symHeight)
            SymbolKey("√", "√()", 1, onInsert, Modifier.weight(1f), "key_sqrt", height = symHeight)
            SymbolKey("∛", "∛()", 1, onInsert, Modifier.weight(1f), "key_cbrt", height = symHeight)
            TextKeyButton(
                label = "|x|",
                style = KeyStyle.SYMBOL,
                onClick = onWrapAbs,
                height = symHeight,
                modifier = Modifier.weight(1f).testTag("key_abs"),
            )
            SymbolKey("π", "π", 0, onInsert, Modifier.weight(1f), "key_pi", height = symHeight)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("(", "(", 0, onInsert, Modifier.weight(1f), "key_lparen", height = symHeight)
            SymbolKey(")", ")", 0, onInsert, Modifier.weight(1f), "key_rparen", height = symHeight)
            SymbolKey("×10ⁿ", "×10^", 0, onInsert, Modifier.weight(1.3f), "key_sci", height = symHeight)
            SymbolKey("ⁿ√", "root(,)", 2, onInsert, Modifier.weight(1f), "key_nroot", height = symHeight)
            SymbolKey(",", ",", 0, onInsert, Modifier.weight(0.7f), "key_comma", height = symHeight)
        }
    }
}

@Composable
private fun AlgebraSymbolRows(
    symHeight: Dp,
    onInsert: (String, Int) -> Unit,
    onWrapAbs: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("x", "x", 0, onInsert, Modifier.weight(1f), "key_var_x", isHighlightVar = true, height = symHeight)
            SymbolKey("y", "y", 0, onInsert, Modifier.weight(1f), "key_var_y", isHighlightVar = true, height = symHeight)
            SymbolKey("z", "z", 0, onInsert, Modifier.weight(1f), "key_var_z", isHighlightVar = true, height = symHeight)
            SymbolKey("a", "a", 0, onInsert, Modifier.weight(1f), "key_var_a", isHighlightVar = true, height = symHeight)
            SymbolKey("b", "b", 0, onInsert, Modifier.weight(1f), "key_var_b", isHighlightVar = true, height = symHeight)
            TextKeyButton(
                label = "|x|",
                style = KeyStyle.SYMBOL,
                onClick = onWrapAbs,
                height = symHeight,
                modifier = Modifier.weight(1.05f).testTag("key_abs"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("=", " = ", 0, onInsert, Modifier.weight(1.1f), "key_eq", height = symHeight)
            SymbolKey("(", "(", 0, onInsert, Modifier.weight(0.9f), "key_lparen", height = symHeight)
            SymbolKey(")", ")", 0, onInsert, Modifier.weight(0.9f), "key_rparen", height = symHeight)
            SymbolKey("x²", "^2", 0, onInsert, Modifier.weight(1f), "key_sq", height = symHeight)
            SymbolKey("xⁿ", "^()", 1, onInsert, Modifier.weight(1f), "key_pow", height = symHeight)
            SymbolKey(";", "; ", 0, onInsert, Modifier.weight(0.9f), "key_semicolon", height = symHeight)
            SymbolKey("√", "√()", 1, onInsert, Modifier.weight(0.95f), "key_sqrt", height = symHeight)
        }
    }
}

@Composable
private fun SetsSymbolRows(
    symHeight: Dp,
    showMore: Boolean,
    onToggleMore: () -> Unit,
    onInsert: (String, Int) -> Unit,
    onWrapAbs: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Row 1: Domains + Set Operators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("ℝ", "ℝ", 0, onInsert, Modifier.weight(1f), "key_domain_r", height = symHeight)
            SymbolKey("ℚ", "ℚ", 0, onInsert, Modifier.weight(1f), "key_domain_q", height = symHeight)
            SymbolKey("ℤ", "ℤ", 0, onInsert, Modifier.weight(1f), "key_domain_z", height = symHeight)
            SymbolKey("ℕ", "ℕ", 0, onInsert, Modifier.weight(1f), "key_domain_n", height = symHeight)
            SymbolKey("∈", " ∈ ", 0, onInsert, Modifier.weight(1f), "key_in", height = symHeight)
            SymbolKey("∪", " ∪ ", 0, onInsert, Modifier.weight(1f), "key_union", height = symHeight)
            SymbolKey("∩", " ∩ ", 0, onInsert, Modifier.weight(1f), "key_intersect", height = symHeight)
        }

        // Row 2: Variables, Braces, Set Bar, Abs, Inequalities
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("x", "x", 0, onInsert, Modifier.weight(1f), "key_var_x", isHighlightVar = true, height = symHeight)
            SymbolKey("A", "A", 0, onInsert, Modifier.weight(1f), "key_var_a", isHighlightVar = true, height = symHeight)
            SymbolKey("B", "B", 0, onInsert, Modifier.weight(1f), "key_var_b", isHighlightVar = true, height = symHeight)
            SymbolKey("{", "{", 0, onInsert, Modifier.weight(0.9f), "key_lbrace", height = symHeight)
            SymbolKey("}", "}", 0, onInsert, Modifier.weight(0.9f), "key_rbrace", height = symHeight)
            SymbolKey("|", " | ", 0, onInsert, Modifier.weight(0.9f), "key_bar", height = symHeight)
            TextKeyButton(
                label = "|x|",
                style = KeyStyle.SYMBOL,
                onClick = onWrapAbs,
                height = symHeight,
                modifier = Modifier.weight(1.05f).testTag("key_abs"),
            )
        }

        // Row 3: Comparisons, Intervals & More toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SymbolKey("=", " = ", 0, onInsert, Modifier.weight(1f), "key_eq", height = symHeight)
            SymbolKey("<", " < ", 0, onInsert, Modifier.weight(1f), "key_lt", height = symHeight)
            SymbolKey(">", " > ", 0, onInsert, Modifier.weight(1f), "key_gt", height = symHeight)
            SymbolKey("≤", " ≤ ", 0, onInsert, Modifier.weight(1f), "key_le", height = symHeight)
            SymbolKey("≥", " ≥ ", 0, onInsert, Modifier.weight(1f), "key_ge", height = symHeight)
            SymbolKey(",", ", ", 0, onInsert, Modifier.weight(0.9f), "key_comma", height = symHeight)
            TextKeyButton(
                label = if (showMore) "کمتر" else "بیشتر",
                style = if (showMore) KeyStyle.CONTROL else KeyStyle.SYMBOL,
                onClick = onToggleMore,
                isPersianText = true,
                height = symHeight,
                modifier = Modifier.weight(1.25f).testTag("key_sets_more"),
            )
        }

        AnimatedVisibility(visible = showMore) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val extras = listOf(
                    "(" to "(",
                    ")" to ")",
                    "[" to "[",
                    "]" to "]",
                    "∉" to " ∉ ",
                    "⊂" to " ⊂ ",
                    "⊆" to " ⊆ ",
                    "≠" to " ≠ ",
                    "∞" to "∞",
                    "∅" to "∅",
                    "y" to "y",
                    "z" to "z",
                    "∨" to " ∨ ",
                    "∧" to " ∧ ",
                )
                extras.forEachIndexed { idx, (lbl, ins) ->
                    TextKeyButton(
                        label = lbl,
                        style = KeyStyle.SYMBOL,
                        onClick = { onInsert(ins, 0) },
                        height = symHeight,
                        modifier = Modifier
                            .padding(vertical = 1.dp)
                            .testTag("key_extra_$idx"),
                        minWidth = 44.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatingSymbolRows(
    symHeight: Dp,
    isQuickMode: Boolean,
    onInsert: (String, Int) -> Unit,
    onSwitchSlot: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isQuickMode) {
            SymbolKey("(", "(", 0, onInsert, Modifier.weight(1f), "key_lparen", height = symHeight)
            SymbolKey(")", ")", 0, onInsert, Modifier.weight(1f), "key_rparen", height = symHeight)
            SymbolKey(".", ".", 0, onInsert, Modifier.weight(1f), "key_repeating_dot", height = symHeight)
            SymbolKey("...", "...", 0, onInsert, Modifier.weight(1.1f), "key_ellipsis", height = symHeight)
            SymbolKey("−", "-", 0, onInsert, Modifier.weight(1f), "key_repeating_sign_kb", height = symHeight)
        } else {
            TextKeyButton(
                label = "− / +",
                style = KeyStyle.SYMBOL,
                onClick = { onInsert("−", 0) },
                height = symHeight,
                modifier = Modifier.weight(1f).testTag("key_repeating_sign_kb"),
            )
            SymbolKey("00", "00", 0, onInsert, Modifier.weight(1f), "key_00", height = symHeight)
            TextKeyButton(
                label = "بخش بعدی (.)",
                style = KeyStyle.SYMBOL,
                isPersianText = true,
                onClick = onSwitchSlot,
                height = symHeight,
                modifier = Modifier.weight(1.6f).testTag("key_repeating_dot_next"),
            )
        }
    }
}

@Composable
private fun RationalizeSymbolRows(
    symHeight: Dp,
    onInsert: (String, Int) -> Unit,
    onOpenFractionBuilder: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SymbolKey("√", "√()", 1, onInsert, Modifier.weight(1.1f), "key_sqrt", isHighlightVar = true, height = symHeight)
        SymbolKey("(", "(", 0, onInsert, Modifier.weight(0.95f), "key_lparen", height = symHeight)
        SymbolKey(")", ")", 0, onInsert, Modifier.weight(0.95f), "key_rparen", height = symHeight)
        SymbolKey("x²", "^2", 0, onInsert, Modifier.weight(1f), "key_sq", height = symHeight)
        SymbolKey("xⁿ", "^()", 1, onInsert, Modifier.weight(1f), "key_pow", height = symHeight)
        TextKeyButton(
            label = "□/□",
            style = KeyStyle.SYMBOL,
            onClick = onOpenFractionBuilder,
            height = symHeight,
            modifier = Modifier.weight(1f).testTag("key_fraction_template"),
        )
    }
}

@Composable
private fun NumericArithmeticPad(
    module: AppModule,
    numHeight: Dp,
    primaryLabel: String,
    primaryTestTag: String,
    onInsert: (String, Int) -> Unit,
    onPrimaryAction: () -> Unit,
) {
    val widePrimary = module == AppModule.REPEATING_DECIMAL || module == AppModule.RATIONALIZE
    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "−"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.forEach { sym ->
                    val isOp = sym in setOf("÷", "×", "−")
                    TextKeyButton(
                        label = sym,
                        style = if (isOp) KeyStyle.OPERATOR else KeyStyle.DIGIT,
                        onClick = { onInsert(sym, 0) },
                        height = numHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$sym"),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextKeyButton(
                label = "0",
                style = KeyStyle.DIGIT,
                onClick = { onInsert("0", 0) },
                height = numHeight,
                modifier = Modifier.weight(if (widePrimary) 0.88f else 1f).testTag("key_0"),
            )
            TextKeyButton(
                label = ".",
                style = KeyStyle.DIGIT,
                onClick = { onInsert(".", 0) },
                height = numHeight,
                modifier = Modifier.weight(if (widePrimary) 0.82f else 1f).testTag("key_dot"),
            )
            TextKeyButton(
                label = primaryLabel,
                style = KeyStyle.PRIMARY_ACTION,
                isPersianText = module != AppModule.CALCULATOR,
                onClick = onPrimaryAction,
                height = numHeight,
                modifier = Modifier.weight(if (widePrimary) 1.42f else 1f).testTag(primaryTestTag),
            )
            TextKeyButton(
                label = "+",
                style = KeyStyle.OPERATOR,
                onClick = { onInsert("+", 0) },
                height = numHeight,
                modifier = Modifier.weight(if (widePrimary) 0.88f else 1f).testTag("key_+"),
            )
        }
    }
}

@Composable
private fun SymbolKey(
    label: String,
    insertText: String,
    cursorBackOffset: Int,
    onInsert: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
    isHighlightVar: Boolean = false,
    height: Dp = 36.dp,
) {
    TextKeyButton(
        label = label,
        style = if (isHighlightVar) KeyStyle.OPERATOR else KeyStyle.SYMBOL,
        onClick = { onInsert(insertText, cursorBackOffset) },
        modifier = modifier.testTag(testTag),
        height = height,
    )
}

@Composable
private fun TextKeyButton(
    label: String,
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPersianText: Boolean = false,
    height: Dp = 40.dp,
    minWidth: Dp? = null,
) {
    val bgColor: Color
    val contentColor: Color
    val borderColor: Color
    when (style) {
        KeyStyle.DIGIT -> {
            bgColor = DarkSurfaceKey
            contentColor = PureWhite
            borderColor = DarkBorder
        }
        KeyStyle.OPERATOR -> {
            bgColor = DarkSurfaceKeyOperator
            contentColor = PureWhite
            borderColor = DarkBorder
        }
        KeyStyle.SYMBOL -> {
            bgColor = DarkSurface
            contentColor = NeutralGray
            borderColor = DarkBorder
        }
        KeyStyle.CONTROL -> {
            bgColor = CrimsonRedSoft
            contentColor = CrimsonRed
            borderColor = CrimsonRedBorder
        }
        KeyStyle.PRIMARY_ACTION -> {
            bgColor = CrimsonRed
            contentColor = PureWhite
            borderColor = CrimsonRed
        }
    }

    val sizedModifier = if (minWidth != null) {
        modifier.height(height).padding(0.dp)
    } else {
        modifier.height(height)
    }

    Surface(
        onClick = onClick,
        modifier = sizedModifier,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = if (minWidth != null) Modifier.padding(horizontal = 12.dp) else Modifier.padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = if (isPersianText) MaterialTheme.typography.labelLarge.fontFamily else MathFontFamily,
                fontWeight = if (style == KeyStyle.PRIMARY_ACTION || style == KeyStyle.DIGIT) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
                fontSize = if (isPersianText) 11.sp else 15.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IconKeyButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    height: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(10.dp),
        color = DarkSurfaceElevated,
        contentColor = PureWhite,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
