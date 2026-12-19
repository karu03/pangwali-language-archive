package org.pangwali.preservation.ui.screens.collections

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.pangwali.preservation.data.db.CollectionProgressSummary
import org.pangwali.preservation.data.repository.CollectionRepository

class CollectionViewModel(
    private val collectionRepository: CollectionRepository
) : ViewModel() {

    val collectionsWithProgress: StateFlow<List<CollectionProgressSummary>> =
        collectionRepository.allCollectionsWithProgress
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun importCollection(context: Context, uri: Uri, customName: String? = null) {
        viewModelScope.launch {
            collectionRepository.importCsvCollection(context, uri, customName)
        }
    }

    fun renameCollection(collectionId: String, newName: String) {
        viewModelScope.launch {
            collectionRepository.renameCollection(collectionId, newName)
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            collectionRepository.deleteCollection(collectionId)
        }
    }
}
