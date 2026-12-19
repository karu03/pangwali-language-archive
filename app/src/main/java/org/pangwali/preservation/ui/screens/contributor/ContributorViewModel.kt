package org.pangwali.preservation.ui.screens.contributor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.data.db.ContributorEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ContributorViewModel(private val contributorManager: ContributorManager) : ViewModel() {

    private val _contributor = contributorManager.currentContributor
    val contributor = _contributor
    val isInitialized = contributorManager.isInitialized

    init {
        viewModelScope.launch {
            contributorManager.resolveContributor()
        }
    }

    fun createProfile(name: String, village: String, role: String? = null) {
        viewModelScope.launch {
            contributorManager.createProfile(name, village, role)
        }
    }
}
