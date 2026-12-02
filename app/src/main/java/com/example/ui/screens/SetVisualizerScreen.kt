package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.math.NumberDomain
import com.example.ui.SetVisualizerUiState
import com.example.ui.components.MathExpressionField
import com.example.ui.components.NumberLineCard
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureWhite

@Composable
fun SetVisualizerDisplayPane(
    state: SetVisualizerUiState,
    onInputChange: (TextFieldValue) -> Unit,
    onSelectDomainTemplate: (NumberDomain) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Domain Quick-Template Strip (ℝ, ℚ, ℤ, ℕ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sets_domain_label),
                style = MaterialTheme.typography.labelMedium,
                color = NeutralGray,
            )
            NumberDomain.entries.forEach { domain ->
                val isSelected = state.selectedDomain == domain
                Surface(
                    onClick = { onSelectDomainTemplate(domain) },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("domain_chip_${domain.name}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) CrimsonRedSoft else DarkSurfaceElevated,
                    contentColor = if (isSelected) PureWhite else NeutralGray,
                    border = BorderStroke(1.dp, if (isSelected) CrimsonRed else DarkBorder),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = domain.symbol,
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                    }
                }
            }
        }

        MathExpressionField(
            value = state.input,
            onValueChange = onInputChange,
            placeholder = stringResource(R.string.sets_hint),
            singleLine = false,
            maxLines = 4,
            fontSize = 18.sp,
            testTag = "sets_input_field",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "sets_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sets_result_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = DarkSurface,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.7f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.sets_result_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = NeutralGray,
                            )
                            if (res.relationTruth != null) {
                                Text(
                                    text = res.displayResult,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (res.relationTruth) PureWhite else CrimsonRed,
                                    modifier = Modifier.testTag("sets_result_text"),
                                )
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = res.displayResult,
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
                                            .testTag("sets_result_text"),
                                    )
                                }
                            }
                        }
                    }

                    NumberLineCard(
                        mathSet = res.resultSet,
                        domain = res.domain,
                    )
                }
            }
        }
    }
}
