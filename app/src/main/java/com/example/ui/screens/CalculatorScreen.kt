package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.math.CalcDisplayMode
import com.example.ui.CalculatorUiState
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.components.MathExpressionField

@Composable
fun CalculatorDisplayPane(
    state: CalculatorUiState,
    onInputChange: (TextFieldValue) -> Unit,
    onModeChange: (CalcDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Mode Switcher Pills: کسری | اعشاری | نماد علمی
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeChip(
                label = stringResource(R.string.calc_mode_fraction),
                selected = state.displayMode == CalcDisplayMode.FRACTION,
                onClick = { onModeChange(CalcDisplayMode.FRACTION) },
                modifier = Modifier.weight(1f).testTag("calc_mode_fraction"),
            )
            ModeChip(
                label = stringResource(R.string.calc_mode_decimal),
                selected = state.displayMode == CalcDisplayMode.DECIMAL,
                onClick = { onModeChange(CalcDisplayMode.DECIMAL) },
                modifier = Modifier.weight(1f).testTag("calc_mode_decimal"),
            )
            ModeChip(
                label = stringResource(R.string.calc_mode_scientific),
                selected = state.displayMode == CalcDisplayMode.SCIENTIFIC,
                onClick = { onModeChange(CalcDisplayMode.SCIENTIFIC) },
                modifier = Modifier.weight(1f).testTag("calc_mode_scientific"),
            )
        }

        MathExpressionField(
            value = state.input,
            onValueChange = onInputChange,
            placeholder = stringResource(R.string.calc_hint),
            singleLine = true,
            fontSize = 22.sp,
            testTag = "calc_input_field",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "calc_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
                val mainAnswer = res.displayFor(state.displayMode)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_card"),
                    shape = MaterialTheme.shapes.medium,
                    color = DarkSurface,
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.calc_result_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeutralGray,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = mainAnswer,
                                fontFamily = MathFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                lineHeight = 34.sp,
                                color = PureWhite,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    textDirection = TextDirection.Ltr,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_result_text"),
                            )
                        }
                        if (res.exactText != res.decimalText || res.decimalText != res.scientificText) {
                            Spacer(modifier = Modifier.height(2.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (state.displayMode != CalcDisplayMode.FRACTION && res.exactText != mainAnswer) {
                                        Text(
                                            text = "= ${res.exactText}",
                                            fontFamily = MathFontFamily,
                                            fontSize = 13.sp,
                                            color = NeutralGray,
                                        )
                                    }
                                    if (state.displayMode != CalcDisplayMode.DECIMAL && res.decimalText != mainAnswer) {
                                        Text(
                                            text = "≈ ${res.decimalText}",
                                            fontFamily = MathFontFamily,
                                            fontSize = 13.sp,
                                            color = NeutralGray,
                                        )
                                    }
                                    if (state.displayMode != CalcDisplayMode.SCIENTIFIC && res.scientificText != mainAnswer) {
                                        Text(
                                            text = res.scientificText,
                                            fontFamily = MathFontFamily,
                                            fontSize = 13.sp,
                                            color = MutedGray,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CrimsonRedSoft else DarkSurfaceElevated,
        contentColor = if (selected) PureWhite else NeutralGray,
        border = BorderStroke(1.dp, if (selected) CrimsonRed else DarkBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ErrorBanner(
    errorMessage: String?,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = errorMessage != null, modifier = modifier) {
        errorMessage?.let { msg ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                shape = MaterialTheme.shapes.small,
                color = CrimsonRedSoft,
                border = BorderStroke(1.dp, ErrorRed),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}
