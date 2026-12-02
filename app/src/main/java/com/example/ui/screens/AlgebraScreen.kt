package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.math.AlgebraResult
import com.example.ui.AlgebraUiState
import com.example.ui.components.MathExpressionField
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureWhite

@Composable
fun AlgebraDisplayPane(
    state: AlgebraUiState,
    onInputChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MathExpressionField(
            value = state.input,
            onValueChange = onInputChange,
            placeholder = stringResource(R.string.algebra_hint),
            singleLine = false,
            maxLines = 4,
            fontSize = 19.sp,
            testTag = "algebra_input_field",
        )

        ErrorBanner(errorMessage = state.errorMessage, testTag = "algebra_error_text")

        AnimatedVisibility(visible = state.result != null) {
            state.result?.let { res ->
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
                        if (isPersianText) {
                            Text(
                                text = res.formatDisplay(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = CrimsonRed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("algebra_result_text"),
                            )
                        } else {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = res.formatDisplay(),
                                    fontFamily = MathFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    lineHeight = 32.sp,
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
    }
}
