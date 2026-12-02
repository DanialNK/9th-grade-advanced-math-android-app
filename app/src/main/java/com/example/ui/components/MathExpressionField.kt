package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.FractionBuilderState
import com.example.ui.FractionSlot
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

/**
 * LTR mathematical expression editor that disables the system IME while preserving
 * full tap-to-position cursor placement, selection, and blinking cursor rendering.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MathExpressionField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "math_expression_input",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    fontSize: TextUnit = 20.sp,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            InterceptPlatformTextInput(
                interceptor = { _, _ -> awaitCancellation() }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (singleLine) 54.dp else 88.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (value.text.isEmpty()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium.copy(color = MutedGray),
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = TextStyle(
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.4f,
                            color = PureWhite,
                            textDirection = TextDirection.Ltr,
                        ),
                        cursorBrush = SolidColor(CrimsonRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(testTag),
                    )
                }
            }
        }
    }
}

/**
 * Compact interactive stacked numerator / denominator fraction template composer.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FractionTemplateCard(
    state: FractionBuilderState,
    onSelectSlot: (FractionSlot) -> Unit,
    onNumeratorChange: (TextFieldValue) -> Unit,
    onDenominatorChange: (TextFieldValue) -> Unit,
    onInsert: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = state.isOpen, modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fraction_template_card"),
            shape = MaterialTheme.shapes.medium,
            color = DarkSurfaceElevated,
            border = BorderStroke(1.5.dp, CrimsonRed),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FractionSlotBox(
                        label = stringResource(R.string.fraction_numerator),
                        value = state.numerator,
                        isActive = state.activeSlot == FractionSlot.NUMERATOR,
                        onFocus = { onSelectSlot(FractionSlot.NUMERATOR) },
                        onValueChange = onNumeratorChange,
                        testTag = "fraction_numerator_input",
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = 2.dp,
                        color = PureWhite,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FractionSlotBox(
                        label = stringResource(R.string.fraction_denominator),
                        value = state.denominator,
                        isActive = state.activeSlot == FractionSlot.DENOMINATOR,
                        onFocus = { onSelectSlot(FractionSlot.DENOMINATOR) },
                        onValueChange = onDenominatorChange,
                        testTag = "fraction_denominator_input",
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Button(
                        onClick = onInsert,
                        enabled = state.numerator.text.isNotBlank() && state.denominator.text.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite,
                            disabledContainerColor = CrimsonRedSoft,
                            disabledContentColor = MutedGray,
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("fraction_insert_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.fraction_insert),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, DarkBorder),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("fraction_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.fraction_cancel),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeutralGray,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FractionSlotBox(
    label: String,
    value: TextFieldValue,
    isActive: Boolean,
    onFocus: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    testTag: String,
) {
    val borderColor = if (isActive) CrimsonRed else DarkBorder
    val bgColor = if (isActive) PureBlack else DarkSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable { onFocus() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) CrimsonRed else MutedGray,
        )
        Spacer(modifier = Modifier.width(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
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
                        fontSize = 16.sp,
                        color = PureWhite,
                        textDirection = TextDirection.Ltr,
                    ),
                    cursorBrush = SolidColor(CrimsonRed),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { if (it.isFocused) onFocus() }
                        .testTag(testTag),
                )
            }
        }
    }
}
