package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest

import androidx.compose.runtime.Composable
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.utils.MoleculeViewModel
import kotlinx.coroutines.flow.Flow
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SuggestViewModel : MoleculeViewModel<SuggestEvent, SuggestState>(), KoinComponent {

    private val suggester: CategorySuggester by inject()
    private val categoryRepository: CategoryRepository by inject()

    @Composable
    override fun models(events: Flow<SuggestEvent>): SuggestState =
        SuggestPresenter(events, suggester, categoryRepository)

    override fun initialValue(): SuggestState = SuggestState()
}
