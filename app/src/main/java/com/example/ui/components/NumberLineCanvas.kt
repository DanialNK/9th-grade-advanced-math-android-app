package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.BigRational
import com.example.math.MathSet
import com.example.math.NumberDomain
import com.example.math.RealInterval
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow

@Stable
internal class NumberLineViewportState(
    initialMin: Double,
    initialMax: Double,
) {
    var viewMin by mutableDoubleStateOf(initialMin)
        private set
    var viewMax by mutableDoubleStateOf(initialMax)
        private set

    fun reset(min: Double, max: Double) {
        viewMin = min
        viewMax = max
    }

    fun panByPixels(dragPx: Float, usableWidthPx: Float) {
        if (usableWidthPx <= 1f || dragPx == 0f || dragPx.isNaN()) return
        val span = (viewMax - viewMin).coerceAtLeast(1e-6)
        val deltaUnits = -(dragPx / usableWidthPx) * span
        val nextMin = (viewMin + deltaUnits).coerceIn(-1_000_000.0, 1_000_000.0 - span)
        viewMin = nextMin
        viewMax = nextMin + span
    }

    fun zoomBy(scaleFactor: Float, focalFraction: Double = 0.5) {
        if (scaleFactor <= 0f || scaleFactor.isNaN()) return
        val oldSpan = (viewMax - viewMin).coerceAtLeast(1e-6)
        val newSpan = (oldSpan / scaleFactor).coerceIn(0.4, 2000.0)
        val clampedFrac = focalFraction.coerceIn(0.0, 1.0)
        val focalValue = viewMin + clampedFrac * oldSpan
        val nextMin = (focalValue - clampedFrac * newSpan).coerceIn(-1_000_000.0, 1_000_000.0 - newSpan)
        viewMin = nextMin
        viewMax = nextMin + newSpan
    }
}

@Composable
fun NumberLineCard(
    mathSet: MathSet,
    domain: NumberDomain,
    modifier: Modifier = Modifier,
) {
    val autoRange = remember(mathSet) { computeInitialRange(mathSet) }
    val viewport = remember(mathSet) { NumberLineViewportState(autoRange.first, autoRange.second) }

    LaunchedEffect(mathSet) {
        viewport.reset(autoRange.first, autoRange.second)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("number_line_card"),
        shape = MaterialTheme.shapes.medium,
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.sets_number_line_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                    )
                    if (mathSet.hasDenseRational && !mathSet.hasContinuousReal) {
                        Text(
                            text = stringResource(R.string.sets_dense_rational_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonRed,
                        )
                    } else if (mathSet.hasDiscreteOnly) {
                        Text(
                            text = "${stringResource(R.string.sets_discrete_note)} (${domain.symbol})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeutralGray,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { viewport.zoomBy(1.4f) },
                        modifier = Modifier.size(48.dp).testTag("number_line_zoom_in"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.sets_zoom_in),
                            tint = PureWhite,
                        )
                    }
                    IconButton(
                        onClick = { viewport.zoomBy(1f / 1.4f) },
                        modifier = Modifier.size(48.dp).testTag("number_line_zoom_out"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.sets_zoom_out),
                            tint = PureWhite,
                        )
                    }
                    IconButton(
                        onClick = { viewport.reset(autoRange.first, autoRange.second) },
                        modifier = Modifier.size(48.dp).testTag("number_line_reset"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.sets_zoom_reset),
                            tint = CrimsonRed,
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = PureBlack,
                    border = BorderStroke(1.dp, DarkSurfaceElevated),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                            .clipToBounds()
                            .semantics {
                                stateDescription = String.format(
                                    java.util.Locale.US,
                                    "%.2f..%.2f",
                                    viewport.viewMin,
                                    viewport.viewMax,
                                )
                            }
                            .testTag("number_line_canvas")
                            .pointerInput(viewport) {
                                val padPx = 28.dp.toPx()
                                val slop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                                    var panLocked = false
                                    var totalDx = 0f
                                    var totalDy = 0f
                                    var prevCentroid = firstDown.position
                                    var prevSpanPx = 0f
                                    var wasMultiTouch = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        val usableWidth = (size.width - 2f * padPx).coerceAtLeast(1f)

                                        if (pressed.size >= 2) {
                                            val p0 = pressed[0].position
                                            val p1 = pressed[1].position
                                            val centroid = (p0 + p1) / 2f
                                            val spanPx = hypot(
                                                (p1.x - p0.x).toDouble(),
                                                (p1.y - p0.y).toDouble(),
                                            ).toFloat()

                                            if (wasMultiTouch && prevSpanPx > 10f && spanPx > 10f) {
                                                val zoom = spanPx / prevSpanPx
                                                val focalFrac = ((centroid.x - padPx) / usableWidth).toDouble()
                                                viewport.zoomBy(zoom, focalFrac)
                                                viewport.panByPixels(centroid.x - prevCentroid.x, usableWidth)
                                            }
                                            wasMultiTouch = true
                                            panLocked = true
                                            prevCentroid = centroid
                                            prevSpanPx = spanPx
                                            pressed.forEach { it.consume() }
                                        } else {
                                            val change = pressed[0]
                                            if (wasMultiTouch) {
                                                wasMultiTouch = false
                                                prevCentroid = change.position
                                                continue
                                            }
                                            val delta = change.positionChange()
                                            if (!panLocked) {
                                                totalDx += delta.x
                                                totalDy += delta.y
                                                val absDx = abs(totalDx)
                                                val absDy = abs(totalDy)
                                                if (absDx > slop * 0.5f && absDx >= absDy * 0.6f) {
                                                    panLocked = true
                                                    viewport.panByPixels(totalDx, usableWidth)
                                                    change.consume()
                                                } else if (absDy > slop * 1.5f && absDy > absDx * 1.8f) {
                                                    break
                                                }
                                            } else {
                                                if (delta.x != 0f) {
                                                    viewport.panByPixels(delta.x, usableWidth)
                                                }
                                                change.consume()
                                            }
                                        }
                                    }
                                }
                            },
                    ) {
                        drawNumberLine(
                            mathSet = mathSet,
                            viewMin = viewport.viewMin,
                            viewMax = viewport.viewMax,
                        )
                    }
                }
            }
        }
    }
}

private fun computeInitialRange(mathSet: MathSet): Pair<Double, Double> {
    if (mathSet.isEmpty) return -5.0 to 5.0

    val finiteValues = mutableListOf<Double>()
    val allIntervals = mathSet.realIntervals + mathSet.rationalIntervals + mathSet.integerIntervals
    for (iv in allIntervals) {
        iv.lower?.let { finiteValues.add(it.toDouble()) }
        iv.upper?.let { finiteValues.add(it.toDouble()) }
    }
    mathSet.discretePoints.forEach { finiteValues.add(it.toDouble()) }

    if (finiteValues.isEmpty()) return -5.0 to 5.0

    val minV = finiteValues.min()
    val maxV = finiteValues.max()
    val span = (maxV - minV).coerceAtLeast(4.0)
    val pad = (span * 0.28).coerceAtLeast(2.0)
    val lo = floor(minV - pad)
    val hi = ceil(maxV + pad)
    return lo to hi
}

private fun chooseTickStep(span: Double): Double {
    val rawStep = span / 8.0
    val mag = 10.0.pow(floor(log10(rawStep)))
    val normalized = rawStep / mag
    val nice = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    val step = nice * mag
    return if (step < 0.05) 0.05 else step
}

private fun DrawScope.drawNumberLine(
    mathSet: MathSet,
    viewMin: Double,
    viewMax: Double,
) {
    val padX = 28.dp.toPx()
    val leftX = padX
    val rightX = size.width - padX
    val usableW = (rightX - leftX).coerceAtLeast(1f)
    val axisY = size.height * 0.56f
    val span = (viewMax - viewMin).coerceAtLeast(1e-6)

    fun xOf(value: Double): Float = leftX + (((value - viewMin) / span).toFloat() * usableW)

    // 1. Subtle vertical tick grid & axis ticks
    val tickStep = chooseTickStep(span)
    val firstTick = ceil(viewMin / tickStep) * tickStep

    val tickPaint = Paint().apply {
        color = android.graphics.Color.rgb(161, 161, 170)
        textSize = 11.dp.toPx()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
        isAntiAlias = true
    }

    val zeroPaint = Paint(tickPaint).apply {
        color = android.graphics.Color.WHITE
        isFakeBoldText = true
    }

    var t = firstTick
    var guard = 0
    while (t <= viewMax + tickStep * 0.001 && guard < 40) {
        guard++
        val x = xOf(t)
        if (x in (leftX + 4f)..(rightX - 4f)) {
            val isZero = kotlin.math.abs(t) < 1e-9
            drawLine(
                color = if (isZero) Color(0xFF3F3F4A) else Color(0xFF1A1A22),
                start = Offset(x, 12.dp.toPx()),
                end = Offset(x, axisY + 8.dp.toPx()),
                strokeWidth = if (isZero) 1.5.dp.toPx() else 1.dp.toPx(),
            )
            drawLine(
                color = if (isZero) PureWhite else NeutralGray,
                start = Offset(x, axisY - 5.dp.toPx()),
                end = Offset(x, axisY + 5.dp.toPx()),
                strokeWidth = if (isZero) 2.dp.toPx() else 1.2.dp.toPx(),
            )
            val label = formatTickLabel(t)
            drawContext.canvas.nativeCanvas.drawText(
                label,
                x,
                axisY + 24.dp.toPx(),
                if (isZero) zeroPaint else tickPaint,
            )
        }
        t += tickStep
    }

    // 2. Main white horizontal number line with end arrows
    drawLine(
        color = PureWhite,
        start = Offset(leftX, axisY),
        end = Offset(rightX, axisY),
        strokeWidth = 2.dp.toPx(),
    )
    drawArrowHead(Offset(leftX, axisY), pointingRight = false, color = PureWhite, arrowSize = 7.dp.toPx())
    drawArrowHead(Offset(rightX, axisY), pointingRight = true, color = PureWhite, arrowSize = 7.dp.toPx())

    // 3. Draw Continuous ℝ intervals
    for (iv in mathSet.realIntervals) {
        drawContinuousInterval(
            iv = iv,
            isDenseRational = false,
            viewMin = viewMin,
            viewMax = viewMax,
            leftX = leftX,
            rightX = rightX,
            axisY = axisY,
            xOf = ::xOf,
        )
    }

    // 4. Draw Dense ℚ intervals (dashed/dense crimson overlay)
    for (iv in mathSet.rationalIntervals) {
        drawContinuousInterval(
            iv = iv,
            isDenseRational = true,
            viewMin = viewMin,
            viewMax = viewMax,
            leftX = leftX,
            rightX = rightX,
            axisY = axisY,
            xOf = ::xOf,
        )
    }

    // 5. Draw Discrete Integer / Natural intervals (individual points ONLY, never continuous!)
    drawDiscreteIntegerIntervals(
        intervals = mathSet.integerIntervals,
        extraPoints = mathSet.discretePoints,
        viewMin = viewMin,
        viewMax = viewMax,
        leftX = leftX,
        rightX = rightX,
        axisY = axisY,
        xOf = ::xOf,
    )
}

private fun DrawScope.drawContinuousInterval(
    iv: RealInterval,
    isDenseRational: Boolean,
    viewMin: Double,
    viewMax: Double,
    leftX: Float,
    rightX: Float,
    axisY: Float,
    xOf: (Double) -> Float,
) {
    val startVal = iv.lower?.toDouble()
    val endVal = iv.upper?.toDouble()

    val startX = when {
        startVal == null -> leftX + 6.dp.toPx()
        startVal < viewMin -> leftX + 6.dp.toPx()
        startVal > viewMax -> return
        else -> xOf(startVal)
    }
    val endX = when {
        endVal == null -> rightX - 6.dp.toPx()
        endVal > viewMax -> rightX - 6.dp.toPx()
        endVal < viewMin -> return
        else -> xOf(endVal)
    }

    if (!iv.isPoint && endX > startX) {
        // Soft red halo
        drawLine(
            color = CrimsonRed.copy(alpha = 0.22f),
            start = Offset(startX, axisY),
            end = Offset(endX, axisY),
            strokeWidth = 14.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Main interval segment
        val pathEffect = if (isDenseRational) {
            PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
        } else null
        drawLine(
            color = CrimsonRed,
            start = Offset(startX, axisY),
            end = Offset(endX, axisY),
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Butt,
            pathEffect = pathEffect,
        )
    }

    // Unbounded left arrow or left endpoint circle
    if (iv.lower == null || (startVal != null && startVal < viewMin)) {
        drawArrowHead(Offset(leftX + 1.dp.toPx(), axisY), pointingRight = false, color = CrimsonRed, arrowSize = 8.dp.toPx())
    } else if (startVal != null && startVal in viewMin..viewMax) {
        drawEndpointCircle(
            center = Offset(startX, axisY),
            included = iv.lowerInclusive,
            label = iv.lower.toExactString(),
        )
    }

    // Unbounded right arrow or right endpoint circle
    if (iv.upper == null || (endVal != null && endVal > viewMax)) {
        drawArrowHead(Offset(rightX - 1.dp.toPx(), axisY), pointingRight = true, color = CrimsonRed, arrowSize = 8.dp.toPx())
    } else if (endVal != null && endVal in viewMin..viewMax && !iv.isPoint) {
        drawEndpointCircle(
            center = Offset(endX, axisY),
            included = iv.upperInclusive,
            label = iv.upper.toExactString(),
        )
    }
}

private fun DrawScope.drawDiscreteIntegerIntervals(
    intervals: List<RealInterval>,
    extraPoints: Set<BigRational>,
    viewMin: Double,
    viewMax: Double,
    leftX: Float,
    rightX: Float,
    axisY: Float,
    xOf: (Double) -> Float,
) {
    val labelPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 11.dp.toPx()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        isAntiAlias = true
    }

    val drawnPoints = mutableListOf<Pair<Double, String>>()

    for (iv in intervals) {
        val lo = maxOf(iv.lower?.toDouble() ?: Double.NEGATIVE_INFINITY, ceil(viewMin))
        val hi = minOf(iv.upper?.toDouble() ?: Double.POSITIVE_INFINITY, floor(viewMax))
        if (lo <= hi && !lo.isInfinite() && !hi.isInfinite()) {
            val count = (hi - lo).toInt()
            if (count <= 60) {
                var k = lo.toLong()
                while (k <= hi.toLong()) {
                    drawnPoints.add(k.toDouble() to k.toString())
                    k++
                }
            }
        }
        if (iv.lower == null || (iv.lower.toDouble() < viewMin)) {
            drawArrowHead(Offset(leftX + 1.dp.toPx(), axisY), pointingRight = false, color = CrimsonRed, arrowSize = 8.dp.toPx())
        }
        if (iv.upper == null || (iv.upper.toDouble() > viewMax)) {
            drawArrowHead(Offset(rightX - 1.dp.toPx(), axisY), pointingRight = true, color = CrimsonRed, arrowSize = 8.dp.toPx())
        }
    }

    for (pt in extraPoints) {
        val d = pt.toDouble()
        if (d in viewMin..viewMax) {
            drawnPoints.add(d to pt.toExactString())
        }
    }

    for ((dVal, label) in drawnPoints) {
        val cx = xOf(dVal)
        if (cx in (leftX + 4f)..(rightX - 4f)) {
            drawCircle(
                color = CrimsonRed.copy(alpha = 0.25f),
                radius = 10.dp.toPx(),
                center = Offset(cx, axisY),
            )
            drawCircle(
                color = CrimsonRed,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, axisY),
            )
            drawContext.canvas.nativeCanvas.drawText(
                label,
                cx,
                axisY - 14.dp.toPx(),
                labelPaint,
            )
        }
    }
}

private fun DrawScope.drawEndpointCircle(
    center: Offset,
    included: Boolean,
    label: String,
) {
    val radius = 6.dp.toPx()
    if (included) {
        drawCircle(
            color = CrimsonRed.copy(alpha = 0.28f),
            radius = 10.dp.toPx(),
            center = center,
        )
        drawCircle(
            color = CrimsonRed,
            radius = radius,
            center = center,
            style = Fill,
        )
    } else {
        drawCircle(
            color = PureBlack,
            radius = radius,
            center = center,
            style = Fill,
        )
        drawCircle(
            color = CrimsonRed,
            radius = radius,
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }

    val endpointPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 11.dp.toPx()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(
        label,
        center.x,
        center.y - 14.dp.toPx(),
        endpointPaint,
    )
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    pointingRight: Boolean,
    color: Color,
    arrowSize: Float,
) {
    val dir = if (pointingRight) -1f else 1f
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x + dir * arrowSize, tip.y - arrowSize * 0.65f)
        lineTo(tip.x + dir * arrowSize, tip.y + arrowSize * 0.65f)
        close()
    }
    drawPath(path = path, color = color, style = Fill)
}

private fun formatTickLabel(value: Double): String {
    if (kotlin.math.abs(value) < 1e-9) return "0"
    val rounded = kotlin.math.round(value)
    return if (kotlin.math.abs(value - rounded) < 1e-6) {
        rounded.toLong().toString()
    } else {
        val oneDec = kotlin.math.round(value * 10.0) / 10.0
        if (kotlin.math.abs(value - oneDec) < 1e-6) {
            String.format(java.util.Locale.US, "%.1f", oneDec)
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }
}
