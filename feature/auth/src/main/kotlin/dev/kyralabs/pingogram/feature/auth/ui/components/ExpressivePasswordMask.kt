package dev.kyralabs.pingogram.feature.auth.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import dev.kyralabs.pingogram.core.ui.transition.isReducedMotion
import dev.kyralabs.pingogram.feature.auth.R
import kotlin.random.Random

private val masks = listOf(
    R.font.mask_flower,
    R.font.mask_sun,
    R.font.mask_clover,
    R.font.mask_cookie,
    R.font.mask_spark,
    R.font.mask_puff,
).map { FontFamily(Font(it)) }

/** Style only the standard masked output. Shapes depend on position, never on the secret. */
@Composable
internal fun expressivePasswordMask(length: Int): VisualTransformation {
    val seed = remember { Random.nextInt() }
    val motion = !isReducedMotion()
    val pulse = remember { Animatable(0f) }
    var previous by remember { mutableIntStateOf(length) }
    LaunchedEffect(length, motion) {
        val growing = length > previous
        previous = length
        pulse.snapTo(0f)
        if (motion && length > 0) {
            pulse.animateTo(if (growing) 1f else -0.5f, tween(85))
            pulse.animateTo(0f, tween(210))
        }
    }
    val colors = MaterialTheme.colorScheme
    val lift = pulse.value
    return remember(seed, colors, lift) {
        val password = PasswordVisualTransformation()
        VisualTransformation { input ->
            val masked = password.filter(input)
            val random = Random(seed)
            val styled = buildAnnotatedString {
                append(masked.text)
                var shape = random.nextInt(masks.size)
                for (index in masked.text.indices) {
                    shape = (shape + random.nextInt(1, masks.size)) % masks.size
                    val bounce = when (masked.text.lastIndex - index) {
                        0 -> lift
                        1 -> lift * 0.4f
                        else -> 0f
                    }
                    addStyle(
                        SpanStyle(
                            fontFamily = masks[shape],
                            color = lerp(colors.primary, colors.tertiary, bounce.coerceIn(0f, 1f)),
                            baselineShift = BaselineShift(bounce * 0.16f),
                        ),
                        index,
                        index + 1,
                    )
                }
            }
            TransformedText(styled, masked.offsetMapping)
        }
    }
}
