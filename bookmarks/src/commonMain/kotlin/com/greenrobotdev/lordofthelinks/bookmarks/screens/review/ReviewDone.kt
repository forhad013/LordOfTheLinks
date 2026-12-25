package com.greenrobotdev.lordofthelinks.bookmarks.screens.review

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.design.motion.AppMotion
import com.greenrobotdev.lordofthelinks.design.motion.rememberReducedMotion

/** Nothing left to review: the tick springs in, then what this visit filed and the way out. */
@Composable
internal fun ReviewDone(sorted: Int, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val still = rememberReducedMotion()
    val scale = remember { Animatable(if (still) 1f else 0f) }
    val spring = AppMotion.spatialSlow<Float>()
    LaunchedEffect(Unit) { scale.animateTo(1f, spring) }

    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                Icons.Filled.Check,
                contentDescription = null,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(56.dp),
            )
        }
        Text(
            if (sorted > 0) "Review done" else "Nothing to review",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            when (sorted) {
                0 -> "Every link has a category. New ones without one will wait here."
                1 -> "1 link sorted. Your Inbox is clear."
                else -> "$sorted links sorted. Your Inbox is clear."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onDone,
            modifier = Modifier.padding(top = 12.dp).widthIn(min = 200.dp).heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Done") }
    }
}
