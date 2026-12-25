package com.greenrobotdev.lordofthelinks.bookmarks.screens.suggest.sheet

import androidx.compose.runtime.Composable
import com.greenrobotdev.lordofthelinks.model.ai.CategorySuggester
import com.greenrobotdev.lordofthelinks.model.repository.CategoryRepository
import com.greenrobotdev.lordofthelinks.utils.MoleculeViewModel
import kotlinx.coroutines.flow.Flow
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SampleViewModel(private val parentId: String?) : MoleculeViewModel<SampleEvent, SampleState>(), KoinComponent {

    private val suggester: CategorySuggester by inject()
    private val categoryRepository: CategoryRepository by inject()

    @Composable
    override fun models(events: Flow<SampleEvent>): SampleState =
        SamplePresenter(events, suggester, categoryRepository, parentId)

    override fun initialValue(): SampleState = SampleState(parentId = parentId)
}
