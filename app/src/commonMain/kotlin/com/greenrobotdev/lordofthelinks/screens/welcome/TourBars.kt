package com.greenrobotdev.lordofthelinks.screens.welcome

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestEvent
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestState
import com.greenrobotdev.lordofthelinks.design.components.button.StandardButton
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.design.motion.AppMotion
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState

/** The footer's left (quiet) and right (main) buttons on a step after the intro. */
internal fun stepButtons(
    step: TourStep,
    ai: AiModelState,
    suggest: SuggestState,
    next: () -> Unit,
    download: () -> Unit,
    onSuggest: (SuggestEvent) -> Unit,
    onDone: () -> Unit,
): Pair<TourButton?, TourButton> = when (step) {
    TourStep.Model -> when (ai) {
        AiModelState.NotDownloaded ->
            TourButton("Not now", onClick = next) to TourButton("Download", onClick = download)
        is AiModelState.Failed -> TourButton("Not now", onClick = next) to TourButton("Try again", onClick = download)
        else -> null to TourButton("Next", onClick = next)
    }
    TourStep.Interests -> TourButton("Skip", onClick = onDone) to
        TourButton("Suggest for ${suggest.selected.size}", enabled = suggest.selected.isNotEmpty(), onClick = next)
    TourStep.Review -> TourButton("Skip", onClick = onDone) to reviewButton(suggest, onSuggest, onDone)
    TourStep.Finish -> null to TourButton("Start saving", onClick = onDone)
}

private fun reviewButton(suggest: SuggestState, onSuggest: (SuggestEvent) -> Unit, onDone: () -> Unit): TourButton {
    val count = suggest.additions.size
    val busy = suggest.isSaving || suggest.groups.orEmpty().any { it.loading }
    return TourButton(
        label = if (count == 0) "Start saving" else "Add $count and start",
        enabled = !busy,
        onClick = { if (count == 0) onDone() else onSuggest(SuggestEvent.Add) },
    )
}

/** Dots and the main button, the same on every page. [main] is null on the intro pages, which have Next. */
@Composable
internal fun TourBottomBar(page: Int, count: Int, main: TourButton?, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TourDots(page, count, Modifier.weight(1f))
        StandardButton(
            text = main?.label ?: if (page == count - 1) "Start saving" else "Next",
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            enabled = main?.enabled ?: true,
            onClick = main?.onClick ?: onNext,
        )
    }
}

@Composable
private fun TourDots(page: Int, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = "Page ${page + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val width by animateDpAsState(
                if (i == page) 24.dp else 8.dp,
                AppMotion.spatialFast(),
                label = "tour dot",
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
            )
        }
    }
}

/** The quiet way out ([skip]) sits top right on every page that has one. */
@Composable
internal fun TourTopBar(page: Int, count: Int, onBack: () -> Unit, skip: TourButton?) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(96.dp)) {
            if (page > 0) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Previous page") { onBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Text(
            "${page + 1} of $count",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
            if (skip != null) {
                Text(
                    skip.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = skip.onClick)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}
