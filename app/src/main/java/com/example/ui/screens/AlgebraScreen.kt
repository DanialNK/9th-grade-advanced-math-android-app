package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import com.example.math.AlgebraMode
import com.example.math.AlgebraResult
import com.example.ui.AlgebraUiState
import com.example.ui.components.MathExpressionField
import com.example.ui.components.ShowStepsToggleCard
import com.example.ui.components.SolutionStepsCard
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureWhite

@Composable
fun AlgebraDisplayPane(
    state: AlgebraUiState,
    onInputChange: (TextFieldValue) -> Unit,
    onModeChange: (AlgebraMode) -> Unit,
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
        // Algebra Operation Mode Strip: حل / خودکار | ساده و بسط | تجزیه
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AlgebraModeChip(
                label = stringResource(R.string.algebra_mode_auto),
                selected = state.mode == AlgebraMode.AUTO,
                onClick = { onModeChange(AlgebraMode.AUTO) },
                modifier = Modifier.weight(1f).testTag("algebra_mode_auto"),
            )
            AlgebraModeChip(
                label = stringResource(R.string.algebra_mode_simplify),
                selected = state.mode == AlgebraMode.SIMPLIFY,
                onClick = { onModeChange(AlgebraMode.SIMPLIFY) },
                modifier = Modifier.weight(1f).testTag("algebra_mode_simplify"),
            )
            AlgebraModeChip(
                label = stringResource(R.string.algebra_mode_factor),
                selected = state.mode == AlgebraMode.FACTOR,
                onClick = { onModeChange(AlgebraMode.FACTOR) },
                modifier = Modifier.weight(1f).testTag("algebra_mode_factor"),
            )
        }

        MathExpressionField(
            value = state.input,
            onValueChange = onInputChange,
            placeholder = stringResource(R.string.algebra_hint),
            singleLine = false,
            maxLines = 4,
            fontSize = 19.sp,
            testTag = "algebra_input_field",
        )

        ShowStepsToggleCard(
            checked = state.showSteps,
            onCheckedChange = onToggleShowSteps,
            toggleTestTag = "algebra_show_steps_toggle",
            checkboxTestTag = "algebra_show_steps_checkbox",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "algebra_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AlgebraResultCard(res = res)

                    AnimatedVisibility(visible = state.showSteps && state.steps.isNotEmpty()) {
                        SolutionStepsCard(
                            steps = state.steps,
                            testTag = "algebra_steps_card",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlgebraModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CrimsonRedSoft else DarkSurfaceElevated,
        contentColor = if (selected) PureWhite else NeutralGray,
        border = BorderStroke(1.dp, if (selected) CrimsonRed else DarkBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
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

@Composable
private fun AlgebraResultCard(res: AlgebraResult) {
    val isPersianText = res is AlgebraResult.NoSolution ||
        res is AlgebraResult.InfiniteSolutions ||
        (res is AlgebraResult.IntervalSolution && res.intervals.size == 1 && res.intervals[0].isAllReals)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("algebra_result_card"),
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
                text = stringResource(R.string.algebra_result_label),
                style = MaterialTheme.typography.labelMedium,
                color = NeutralGray,
            )
            when {
                isPersianText -> {
                    Text(
                        text = res.formatDisplay(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonRed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("algebra_result_text"),
                    )
                }
                res is AlgebraResult.ParametricSolution -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${res.condition}  ⇒  ${res.variable} = ${res.generalSolution}",
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            color = PureWhite,
                            style = MaterialTheme.typography.titleLarge.copy(
                                textDirection = TextDirection.Ltr,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("algebra_result_text"),
                        )
                    }
                    res.specialCases.forEach { caseText ->
                        Text(
                            text = caseText,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeutralGray,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                else -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = res.formatDisplay(),
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = PureWhite,
                            style = MaterialTheme.typography.titleLarge.copy(
                                textDirection = TextDirection.Ltr,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("algebra_result_text"),
                        )
                    }
                }
            }
        }
    }
}
