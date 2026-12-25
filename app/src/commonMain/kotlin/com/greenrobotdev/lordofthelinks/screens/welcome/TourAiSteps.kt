package com.greenrobotdev.lordofthelinks.screens.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.InterestsPage
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestEvent
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestReviewPage
import com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.SuggestState
import com.greenrobotdev.lordofthelinks.design.components.layout.appVerticalScroll
import com.greenrobotdev.lordofthelinks.design.foundation.icon.AppIcon
import com.greenrobotdev.lordofthelinks.model.ai.AiModelState

/** The pages after the five intro ones. */
internal enum class TourStep { Model, Interests, Review, Finish }

/** Interests and review need a model on the phone; without AI support the tour is unchanged. */
internal fun tourSteps(ai: AiModelState): List<TourStep> = when (ai) {
    AiModelState.Unsupported -> emptyList()
    AiModelState.Ready -> listOf(TourStep.Model, TourStep.Interests, TourStep.Review)
    else -> listOf(TourStep.Model, TourStep.Finish)
}

internal class TourButton(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

@Composable
internal fun TourStepPage(
    step: TourStep,
    ai: AiModelState,
    suggest: SuggestState,
    onSuggest: (SuggestEvent) -> Unit,
    onCancelDownload: () -> Unit,
) {
    when (step) {
        TourStep.Model -> ModelPage(ai, onCancelDownload)
        TourStep.Interests -> Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
            StepTitle(
                "YOUR INTERESTS", "What do you save most?",
                "Pick some and AI will suggest subcategories.",
            )
            InterestsPage(suggest, onSuggest, Modifier.weight(1f))
        }
        TourStep.Review -> Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            StepTitle("SUGGESTED FOR YOU", "Keep what fits", "Nothing is added until you tap Add.")
            SuggestReviewPage(suggest, onSuggest, Modifier.weight(1f))
        }
        TourStep.Finish -> Column(Modifier.fillMaxSize().appVerticalScroll(rememberScrollState())) {
            Hero { Sparkle() }
            Box(Modifier.padding(horizontal = 28.dp)) {
                StepTitle(
                    "YOU ARE SET", "Start saving",
                    "Your basic categories are ready. You can turn on AI suggestions any time in Settings.",
                )
            }
        }
    }
}

@Composable
private fun ModelPage(ai: AiModelState, onCancel: () -> Unit) {
    Column(Modifier.fillMaxSize().appVerticalScroll(rememberScrollState())) {
        Hero { if (ai is AiModelState.Downloading) Progress(ai.progress) else Sparkle() }
        Column(Modifier.padding(horizontal = 28.dp)) {
            StepTitle(
                "SMART CATEGORIES", modelHeadline(ai),
                "A small model suggests categories from your interests. It runs on your phone, " +
                    "and nothing you save leaves it.",
            )
            when (ai) {
                is AiModelState.Downloading -> TextButton(onClick = onCancel) { Text("Cancel download") }
                is AiModelState.Failed -> Text(ai.reason, color = MaterialTheme.colorScheme.error)
                AiModelState.Ready -> Unit
                else -> Text(
                    "0.6 GB, one time. Wi-Fi is best. By downloading you accept the Gemma Terms of Use.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun modelHeadline(ai: AiModelState) = when (ai) {
    is AiModelState.Downloading -> "Getting the model"
    AiModelState.Ready -> "AI is ready"
    else -> "Let AI sort with you"
}

@Composable
private fun Hero(content: @Composable () -> Unit) {
    Box(
        Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth().height(280.dp)
            .clip(RoundedCornerShape(36.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Sparkle() {
    AppIcon(
        Icons.Filled.AutoAwesome,
        contentDescription = null,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(120.dp),
    )
}

@Composable
private fun Progress(progress: Float) {
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(160.dp), strokeWidth = 14.dp)
        Text(
            "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun StepTitle(eyebrow: String, headline: String, body: String) {
    Column(Modifier.padding(top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            eyebrow,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            headline,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.semantics { heading() },
        )
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
