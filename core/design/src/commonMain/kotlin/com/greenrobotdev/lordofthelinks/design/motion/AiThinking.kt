package com.greenrobotdev.lordofthelinks.design.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon

/** Steady loops while the model works, so fixed tweens, not springs. */
private const val FLOW_MS = 1600
private const val TWINKLE_MS = 700
private const val SMALL = 0.7f
private const val TILT = 25f

/**
 * "The model is working": colours flow across a pill while its sparkle twinkles. Read in the draw and
 * layer phases only, so nothing recomposes per frame; still when the user turned animations off.
 */
@Composable
fun AiThinking(label: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val band = listOf(colors.primaryContainer, colors.tertiaryContainer, colors.primaryContainer)
    val still = rememberReducedMotion()
    val flow = if (still) remember { mutableFloatStateOf(0f) } else loop("flow", FLOW_MS, RepeatMode.Restart)
    val twinkle = if (still) remember { mutableFloatStateOf(1f) } else loop("twinkle", TWINKLE_MS, RepeatMode.Reverse)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .drawBehind {
                val x = flow.value * size.width * 2 // one full repeat of the mirrored band, so no jump
                drawRect(
                    Brush.linearGradient(
                        band,
                        start = Offset(x, 0f),
                        end = Offset(x + size.width, 0f),
                        tileMode = TileMode.Mirror,
                    )
                )
            }
            .heightIn(min = 40.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            color = colors.onPrimaryContainer,
            modifier = Modifier.size(18.dp).graphicsLayer {
                val scale = SMALL + (1f - SMALL) * twinkle.value
                scaleX = scale
                scaleY = scale
                rotationZ = TILT * (twinkle.value - 1f)
            },
        )
        Text(label, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
    }
}

@Composable
private fun loop(label: String, millis: Int, mode: RepeatMode): State<Float> =
    rememberInfiniteTransition(label = label).animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(millis, easing = LinearEasing), mode),
        label = label,
    )
