package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.RationalizeSlot
import com.example.ui.RationalizeUiState
import com.example.ui.components.ShowStepsToggleCard
import com.example.ui.components.SolutionStepsCard
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedBorder
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.awaitCancellation

@Composable
fun RationalizeDisplayPane(
    state: RationalizeUiState,
    onSelectSlot: (RationalizeSlot) -> Unit,
    onNumeratorChange: (TextFieldValue) -> Unit,
    onDenominatorChange: (TextFieldValue) -> Unit,
    onLoadExample: (String, String) -> Unit,
    onToggleShowSteps: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Stacked Fraction Composer (Numerator / Denominator)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RationalizeFractionField(
                    label = stringResource(R.string.rationalize_num_label),
                    value = state.numerator,
                    placeholder = stringResource(R.string.rationalize_num_hint),
                    isActive = state.activeSlot == RationalizeSlot.NUMERATOR,
                    onFocus = { onSelectSlot(RationalizeSlot.NUMERATOR) },
                    onValueChange = onNumeratorChange,
                    testTag = "rationalize_numerator_input",
                )

                HorizontalDivider(
                    thickness = 2.5.dp,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                RationalizeFractionField(
                    label = stringResource(R.string.rationalize_den_label),
                    value = state.denominator,
                    placeholder = stringResource(R.string.rationalize_den_hint),
                    isActive = state.activeSlot == RationalizeSlot.DENOMINATOR,
                    onFocus = { onSelectSlot(RationalizeSlot.DENOMINATOR) },
                    onValueChange = onDenominatorChange,
                    testTag = "rationalize_denominator_input",
                )
            }
        }

        // Quick Example Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple("1 / √2", "1", "√(2)"),
                Triple("1 / (2 + √3)", "1", "2 + √(3)"),
                Triple("1 / (√5 - √2)", "1", "√(5) - √(2)"),
                Triple("6 / √8", "6", "√(8)"),
                Triple("(2 + √3) / (√5 + √2)", "2 + √(3)", "√(5) + √(2)"),
            ).forEachIndexed { idx, (label, num, den) ->
                Surface(
                    onClick = { onLoadExample(num, den) },
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("rationalize_example_$idx"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = label,
                                fontFamily = MathFontFamily,
                                fontSize = 12.sp,
                                color = NeutralGray,
                            )
                        }
                    }
                }
            }
        }

        ShowStepsToggleCard(
            checked = state.showSteps,
            onCheckedChange = onToggleShowSteps,
            toggleTestTag = "rationalize_show_steps_toggle",
            checkboxTestTag = "rationalize_show_steps_checkbox",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "rationalize_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rationalize_result_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = DarkSurface,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.7f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.rationalize_result_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeutralGray,
                                )
                                if (res.alreadyRational) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CrimsonRedSoft,
                                        border = BorderStroke(1.dp, CrimsonRedBorder),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.rationalize_already_rational_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = res.finalText,
                                    fontFamily = MathFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    lineHeight = 32.sp,
                                    color = PureWhite,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        textDirection = TextDirection.Ltr,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("rationalize_result_text"),
                                )
                            }

                            res.conjugateText?.let { conj ->
                                HorizontalDivider(color = DarkBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.rationalize_conjugate_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeutralGray,
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = conj,
                                            fontFamily = MathFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = CrimsonRed,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.showSteps && res.steps.isNotEmpty()) {
                        SolutionStepsCard(
                            steps = res.steps,
                            testTag = "rationalize_steps_card",
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RationalizeFractionField(
    label: String,
    value: TextFieldValue,
    placeholder: String,
    isActive: Boolean,
    onFocus: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    testTag: String,
) {
    val borderColor = if (isActive) CrimsonRed else DarkBorder
    val bgColor = if (isActive) PureBlack else DarkSurfaceElevated

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onFocus() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) CrimsonRed else NeutralGray,
        )
        Spacer(modifier = Modifier.width(12.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray,
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = {
                            onFocus()
                            onValueChange(it)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            color = PureWhite,
                            textDirection = TextDirection.Ltr,
                        ),
                        cursorBrush = SolidColor(CrimsonRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (it.isFocused) onFocus() }
                            .testTag(testTag),
                    )
                }
            }
        }
    }
}
