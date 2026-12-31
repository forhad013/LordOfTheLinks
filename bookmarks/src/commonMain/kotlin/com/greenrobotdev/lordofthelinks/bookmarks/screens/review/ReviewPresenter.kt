package com.greenrobotdev.lordofthelinks.bookmarks.screens.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.greenrobotdev.lordofthelinks.bookmarks.screens.add.components.linkText
import com.greenrobotdev.lordofthelinks.model.Category
import com.greenrobotdev.lordofthelinks.model.Link
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.pickDeepest
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.model.repository.LinkRepository
import com.greenrobotdev.lordofthelinks.utils.MoleculeViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class ReviewState(
    val isLoading: Boolean = true,
    /** Links with no category, newest first. */
    val links: List<Link> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** linkId → suggested or chosen category; a null value means nothing fits, absent means not asked yet. */
    val picks: Map<String, String?> = emptyMap(),
    /** Links whose category the user picked, so it isn't shown as the AI's suggestion. */
    val chosen: Set<String> = emptySet(),
    /** The links filed by the last accept, for Undo. */
    val filed: List<String> = emptyList(),
    /** How many this review has filed, for the summary at the end. */
    val sorted: Int = 0,
) {
    fun categoryOf(link: Link): Category? = categories.firstOrNull { it.id == picks[link.id] }
    /** The link the model is being asked about now. */
    val thinkingId: String? get() = if (categories.isEmpty()) null else links.firstOrNull { it.id !in picks }?.id
    val ready: List<String> get() = links.filter { categoryOf(it) != null }.map { it.id }
}

sealed interface ReviewEvent {
    data class Choose(val linkId: String, val categoryId: String?) : ReviewEvent
    data class Accept(val linkIds: List<String>) : ReviewEvent
    data object Undo : ReviewEvent
    data class Delete(val linkId: String) : ReviewEvent
}

class ReviewViewModel : MoleculeViewModel<ReviewEvent, ReviewState>(), KoinComponent {
    private val linkRepository: LinkRepository by inject()
    private val categoryRepository: CategoryRepository by inject()
    private val suggester: CategorySuggester by inject()

    @Composable
    override fun models(events: Flow<ReviewEvent>): ReviewState =
        ReviewPresenter(events, linkRepository, categoryRepository, suggester)

    override fun initialValue(): ReviewState = ReviewState()
}

@Composable
fun ReviewPresenter(
    events: Flow<ReviewEvent>,
    linkRepository: LinkRepository,
    categoryRepository: CategoryRepository,
    suggester: CategorySuggester,
): ReviewState {
    var links by remember { mutableStateOf<List<Link>?>(null) }
    var categorized by remember { mutableStateOf<Set<String>?>(null) }
    var categories by remember { mutableStateOf(emptyList<Category>()) }
    var picks by remember { mutableStateOf(emptyMap<String, String?>()) }
    var chosen by remember { mutableStateOf(emptySet<String>()) }
    var filed by remember { mutableStateOf(emptyList<String>()) }
    var sorted by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        linkRepository.getLinks().collect { result -> result.onSuccess { links = it } }
    }
    LaunchedEffect(Unit) {
        categoryRepository.getCategories().collect { result -> result.onSuccess { categories = it } }
    }
    LaunchedEffect(Unit) {
        categoryRepository.getLinkCategoryIds().collect { result -> result.onSuccess { categorized = it.keys } }
    }

    val waiting = categorized?.let { done -> links?.filterNot { it.id in done } }
        ?.sortedByDescending { it.createdAt ?: Long.MIN_VALUE }

    // One suggestion at a time, ahead of the user, in list order
    val next = if (categories.isEmpty()) null else waiting?.firstOrNull { it.id !in picks }
    LaunchedEffect(next?.id) {
        if (next != null) {
            val text = linkText(next.title, next.url, next.fetchedDescription)
            val category = if (text.isBlank()) {
                null
            } else {
                pickDeepest(categories) { suggester.pickFolder(text, it).getOrNull() }
            }
            if (next.id !in picks) picks = picks + (next.id to category?.id) // the user may have chosen meanwhile
        }
    }

    LaunchedEffect(Unit) {
        events.collect { event ->
            when (event) {
                is ReviewEvent.Choose -> {
                    picks = picks + (event.linkId to event.categoryId)
                    chosen = chosen + event.linkId
                }
                is ReviewEvent.Accept -> {
                    filed = event.linkIds.filter { id ->
                        val categoryId = picks[id]
                        categoryId != null && categoryRepository.assignLinkToCategory(id, categoryId).first().isSuccess
                    }
                    sorted += filed.size
                }
                ReviewEvent.Undo -> {
                    filed.forEach { categoryRepository.clearLinkCategory(it).first() }
                    sorted -= filed.size
                    filed = emptyList()
                }
                is ReviewEvent.Delete -> linkRepository.deleteLink(event.linkId).first()
            }
        }
    }

    return ReviewState(waiting == null, waiting.orEmpty(), categories, picks, chosen, filed, sorted)
}
