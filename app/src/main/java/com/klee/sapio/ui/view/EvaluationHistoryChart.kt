package com.klee.sapio.ui.view

import android.view.animation.OvershootInterpolator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.klee.sapio.ui.model.Rating

private const val MAX_POINTS = 8
private val POINT_RADIUS = 3.dp
private val LINE_WIDTH = 1.5.dp

private val GOOD_COLOR = Color(0xFF4CAF50)
private val AVERAGE_COLOR = Color(0xFFFFC107)
private val BAD_COLOR = Color(0xFFF44336)
private val LINE_COLOR = Color(0x66888888)

private const val STEP_DURATION_MS = 120
private const val START_DELAY_MS = 300
private const val OVERSHOOT_TENSION = 2.5f
private const val LINE_START = 0.5f
internal val OVERSHOOT = OvershootInterpolator(OVERSHOOT_TENSION).let { interpolator ->
    Easing { fraction -> interpolator.getInterpolation(fraction) }
}

@Composable
fun EvaluationHistoryChart(ratings: List<Int>, modifier: Modifier = Modifier) {
    val points = ratings.takeLast(MAX_POINTS)
    val progress = rememberTrendProgress(points)

    Canvas(modifier) {
        val radius = POINT_RADIUS.toPx()
        val offsets = points.mapIndexed { index, rating ->
            Offset(
                x = horizontalPosition(index, points.size, size.width, radius),
                y = verticalPosition(rating, size.height, radius)
            )
        }

        offsets.zipWithNext().forEachIndexed { index, (from, to) ->
            drawLine(
                color = LINE_COLOR,
                start = from,
                end = lerp(from, to, lineReveal(progress.value, index)),
                strokeWidth = LINE_WIDTH.toPx(),
                cap = StrokeCap.Round
            )
        }

        offsets.forEachIndexed { index, offset ->
            drawCircle(
                color = ratingColor(points[index]),
                radius = radius * dotScale(progress.value, index),
                center = offset
            )
        }
    }
}

@Composable
private fun rememberTrendProgress(points: List<Int>): Animatable<Float, *> {
    val progress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        progress.animateTo(
            targetValue = points.size.toFloat(),
            animationSpec = tween(
                durationMillis = STEP_DURATION_MS * points.size,
                delayMillis = START_DELAY_MS,
                easing = LinearEasing
            )
        )
    }

    return progress
}

private fun dotScale(progress: Float, index: Int): Float {
    val fraction = (progress - index).coerceIn(0f, 1f)

    return OVERSHOOT.transform(fraction)
}

private fun lineReveal(progress: Float, index: Int): Float {
    return ((progress - index - LINE_START) / (1f - LINE_START)).coerceIn(0f, 1f)
}

private fun horizontalPosition(index: Int, count: Int, width: Float, radius: Float): Float {
    if (count == 1) {
        return width / 2
    }

    val span = width - radius * 2

    return radius + span * index / (count - 1)
}

private fun verticalPosition(rating: Int, height: Float, radius: Float): Float {
    val span = height - radius * 2

    return radius + span * levelOf(rating) / 2
}

private fun levelOf(rating: Int): Float {
    return when (rating) {
        Rating.GOOD -> 0f
        Rating.AVERAGE -> 1f
        else -> 2f
    }
}

fun ratingColor(rating: Int): Color {
    return when (rating) {
        Rating.GOOD -> GOOD_COLOR
        Rating.AVERAGE -> AVERAGE_COLOR
        else -> BAD_COLOR
    }
}
