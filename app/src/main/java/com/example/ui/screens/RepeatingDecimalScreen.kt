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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.RepeatingDecimalUiState
import com.example.ui.RepeatingSlot
import com.example.ui.components.MathExpressionField
import com.example.ui.components.ShowStepsToggleCard
import com.example.ui.components.SolutionStepsCard
import com.example.ui.theme.CrimsonRed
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
fun RepeatingDecimalDisplayPane(
    state: RepeatingDecimalUiState,
    onToggleSign: () -> Unit,
    onSelectSlot: (RepeatingSlot) -> Unit,
    onIntChange: (TextFieldValue) -> Unit,
    onNonRepChange: (TextFieldValue) -> Unit,
    onRepChange: (TextFieldValue) -> Unit,
    onQuickModeChange: (Boolean) -> Unit,
    onQuickNotationChange: (TextFieldValue) -> Unit,
    onLoadExample: (Boolean, String, String, String) -> Unit,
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
        // Input Mode Tabs: بخش‌بندی دقیق | ورود متنی سریع
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeTogglePill(
                label = "بخش‌بندی دقیق (۰.۱۶̄)",
                selected = !state.isQuickMode,
                onClick = { onQuickModeChange(false) },
                modifier = Modifier.weight(1f).testTag("repeating_mode_segmented"),
            )
            ModeTogglePill(
                label = "ورود متنی 0.1(6)",
                selected = state.isQuickMode,
                onClick = { onQuickModeChange(true) },
                modifier = Modifier.weight(1f).testTag("repeating_mode_quick"),
            )
        }

        if (state.isQuickMode) {
            MathExpressionField(
                value = state.quickNotation,
                onValueChange = onQuickNotationChange,
                placeholder = "مثال: 0.1(6) یا 0.333... یا -1.25(45)",
                singleLine = true,
                fontSize = 20.sp,
                testTag = "repeating_quick_input",
            )
        } else {
            // Segmented Visual Input: Sign | Integer . NonRepeating | Overlined Repeating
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Live Repeating Number Preview Bar
                    val intPreview = state.integerPart.text.ifEmpty { "0" }
                    val nonRepPreview = state.nonRepeatingPart.text
                    val repPreview = state.repeatingPart.text
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureBlack,
                        border = BorderStroke(1.dp, DarkSurfaceElevated),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.repeating_preview_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeutralGray,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = (if (state.isNegative) "-" else "") + "$intPreview.$nonRepPreview",
                                        fontFamily = MathFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = PureWhite,
                                    )
                                    if (repPreview.isNotEmpty()) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .width((repPreview.length * 13).coerceAtLeast(14).dp)
                                                    .height(2.5.dp)
                                                    .background(CrimsonRed),
                                            )
                                            Text(
                                                text = repPreview,
                                                fontFamily = MathFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp,
                                                color = CrimsonRed,
                                            )
                                        }
                                        Text(
                                            text = "  =  ${if (state.isNegative) "-" else ""}$intPreview.$nonRepPreview$repPreview$repPreview...",
                                            fontFamily = MathFontFamily,
                                            fontSize = 13.sp,
                                            color = NeutralGray,
                                            maxLines = 1,
                                            modifier = Modifier.padding(bottom = 3.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "_",
                                            fontFamily = MathFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = CrimsonRed,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4 Interactive Segments (LTR numeric order: [Sign] [Int] . [NonRep] [Rep])
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Sign Toggle
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.repeating_sign_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralGray,
                                )
                                Surface(
                                    onClick = onToggleSign,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (state.isNegative) CrimsonRedSoft else DarkSurfaceElevated,
                                    border = BorderStroke(1.dp, if (state.isNegative) CrimsonRed else DarkBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .width(48.dp)
                                        .testTag("repeating_sign_toggle"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (state.isNegative) "−" else "+",
                                            fontFamily = MathFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = if (state.isNegative) CrimsonRed else PureWhite,
                                        )
                                    }
                                }
                            }

                            RepeatingSegmentField(
                                label = stringResource(R.string.repeating_int_label),
                                value = state.integerPart,
                                placeholder = "0",
                                isActive = state.activeSlot == RepeatingSlot.INTEGER,
                                isRepeatingAccent = false,
                                onFocus = { onSelectSlot(RepeatingSlot.INTEGER) },
                                onValueChange = onIntChange,
                                testTag = "repeating_int_input",
                                modifier = Modifier.weight(0.9f),
                            )

                            Text(
                                text = ".",
                                fontFamily = MathFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                color = PureWhite,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )

                            RepeatingSegmentField(
                                label = stringResource(R.string.repeating_nonrep_label),
                                value = state.nonRepeatingPart,
                                placeholder = "اختیاری",
                                isActive = state.activeSlot == RepeatingSlot.NON_REPEATING,
                                isRepeatingAccent = false,
                                onFocus = { onSelectSlot(RepeatingSlot.NON_REPEATING) },
                                onValueChange = onNonRepChange,
                                testTag = "repeating_nonrep_input",
                                modifier = Modifier.weight(1.1f),
                            )

                            RepeatingSegmentField(
                                label = stringResource(R.string.repeating_rep_label),
                                value = state.repeatingPart,
                                placeholder = "متناوب",
                                isActive = state.activeSlot == RepeatingSlot.REPEATING,
                                isRepeatingAccent = true,
                                onFocus = { onSelectSlot(RepeatingSlot.REPEATING) },
                                onValueChange = onRepChange,
                                testTag = "repeating_rep_input",
                                modifier = Modifier.weight(1.2f),
                            )
                        }
                    }
                }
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
                Triple("0.(3)", false, Triple("0", "", "3")),
                Triple("0.1(6)", false, Triple("0", "1", "6")),
                Triple("0.(27)", false, Triple("0", "", "27")),
                Triple("-1.25(45)", true, Triple("1", "25", "45")),
                Triple("0.(142857)", false, Triple("0", "", "142857")),
            ).forEachIndexed { idx, (label, neg, parts) ->
                Surface(
                    onClick = { onLoadExample(neg, parts.first, parts.second, parts.third) },
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("repeating_example_$idx"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = label,
                                fontFamily = MathFontFamily,
                                fontSize = 13.sp,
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
            toggleTestTag = "repeating_show_steps_toggle",
            checkboxTestTag = "repeating_show_steps_checkbox",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "repeating_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("repeating_result_card"),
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
                            Text(
                                text = stringResource(R.string.repeating_result_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = NeutralGray,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = res.simplifiedText,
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
                                        .testTag("repeating_result_text"),
                                )
                            }
                            HorizontalDivider(color = DarkBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.repeating_unsimplified_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralGray,
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = res.unsimplifiedFractionText,
                                        fontFamily = MathFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = CrimsonRed,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.repeating_decimal_eq_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeutralGray,
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = res.expandedPreview,
                                        fontFamily = MathFontFamily,
                                        fontSize = 13.sp,
                                        color = NeutralGray,
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.showSteps && res.steps.isNotEmpty()) {
                        SolutionStepsCard(
                            steps = res.steps,
                            testTag = "repeating_steps_card",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CrimsonRedSoft else DarkSurfaceElevated,
        contentColor = if (selected) PureWhite else NeutralGray,
        border = BorderStroke(1.dp, if (selected) CrimsonRed else DarkBorder),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RepeatingSegmentField(
    label: String,
    value: TextFieldValue,
    placeholder: String,
    isActive: Boolean,
    isRepeatingAccent: Boolean,
    onFocus: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        isActive -> CrimsonRed
        isRepeatingAccent -> CrimsonRed.copy(alpha = 0.55f)
        else -> DarkBorder
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isRepeatingAccent) CrimsonRed else NeutralGray,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isActive) PureBlack else DarkSurfaceElevated)
                .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                .clickable { onFocus() }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isRepeatingAccent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 5.dp, start = 10.dp, end = 10.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(CrimsonRed),
                )
            }
            if (value.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGray,
                    maxLines = 1,
                )
            }
            InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
                BasicTextField(
                    value = value,
                    onValueChange = {
                        onFocus()
                        onValueChange(it)
                    },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = MathFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (isRepeatingAccent) CrimsonRed else PureWhite,
                        textAlign = TextAlign.Center,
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
