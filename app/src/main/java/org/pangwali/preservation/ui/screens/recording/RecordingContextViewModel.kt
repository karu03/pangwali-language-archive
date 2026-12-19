 package org.pangwali.preservation.ui.screens.recording

import androidx.lifecycle.ViewModel
import org.pangwali.preservation.data.db.DatasetCategory
import org.pangwali.preservation.data.db.RecordingType
import org.pangwali.preservation.data.db.Dialect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RecordingProfile {
    RAW, PROMPT, TRANSCRIBED
}

class RecordingContextViewModel : ViewModel() {
    private val _activeProfile = MutableStateFlow(RecordingProfile.RAW)
    val activeProfile = _activeProfile.asStateFlow()

    private val _activePromptId = MutableStateFlow<String?>(null)
    val activePromptId = _activePromptId.asStateFlow()

    private val _activePromptTitle = MutableStateFlow<String?>(null)
    val activePromptTitle = _activePromptTitle.asStateFlow()

    private val _activeCollectionId = MutableStateFlow<String?>(null)
    val activeCollectionId = _activeCollectionId.asStateFlow()

    private val _activeCardId = MutableStateFlow<String?>(null)
    val activeCardId = _activeCardId.asStateFlow()

    private val _activeCategory = MutableStateFlow(DatasetCategory.OTHER)
    val activeCategory = _activeCategory.asStateFlow()

    private val _activeRecordingType = MutableStateFlow(RecordingType.RAW)
    val activeRecordingType = _activeRecordingType.asStateFlow()

    private val _activeDialect = MutableStateFlow(Dialect.OTHER)
    val activeDialect = _activeDialect.asStateFlow()

    fun setProfile(profile: RecordingProfile) {
        _activeProfile.value = profile
        when (profile) {
            RecordingProfile.RAW -> {
                _activeRecordingType.value = RecordingType.RAW
                _activeCategory.value = DatasetCategory.OTHER
            }
            RecordingProfile.PROMPT -> {
                _activeRecordingType.value = RecordingType.PROMPT
                _activeCategory.value = DatasetCategory.DAILY_LIFE
            }
            RecordingProfile.TRANSCRIBED -> {
                _activeRecordingType.value = RecordingType.TRANSCRIBED
                _activeCategory.value = DatasetCategory.OTHER
            }
        }
    }

    fun setPrompt(id: String?, title: String, category: DatasetCategory, type: RecordingType = RecordingType.PROMPT) {
        _activePromptId.value = id
        _activePromptTitle.value = title
        _activeCollectionId.value = null
        _activeCardId.value = null
        _activeCategory.value = category
        _activeRecordingType.value = type
        _activeProfile.value = if (type == RecordingType.TRANSCRIBED) RecordingProfile.TRANSCRIBED else RecordingProfile.PROMPT
    }

    fun setCardContext(collectionId: String?, cardId: String?, title: String, category: DatasetCategory) {
        _activeCollectionId.value = collectionId
        _activeCardId.value = cardId
        _activePromptId.value = cardId
        _activePromptTitle.value = title
        _activeCategory.value = category
        _activeRecordingType.value = RecordingType.TRANSCRIBED
        _activeProfile.value = RecordingProfile.TRANSCRIBED
    }

    fun setRecordingContext(type: RecordingType, category: DatasetCategory) {
        _activeRecordingType.value = type
        _activeCategory.value = category
    }

    fun setDialect(dialect: Dialect) {
        _activeDialect.value = dialect
    }

    fun clearPrompt() {
        _activePromptId.value = null
        _activePromptTitle.value = null
        _activeCollectionId.value = null
        _activeCardId.value = null
        _activeCategory.value = DatasetCategory.OTHER
        _activeRecordingType.value = RecordingType.RAW
        _activeProfile.value = RecordingProfile.RAW
    }
}
