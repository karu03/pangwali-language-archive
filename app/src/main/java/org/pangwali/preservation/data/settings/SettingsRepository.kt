package org.pangwali.preservation.data.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("pangwali_settings", Context.MODE_PRIVATE)
    
    private val _isAutoSaveEnabled = MutableStateFlow(prefs.getBoolean("auto_save", true))
    val isAutoSaveEnabled = _isAutoSaveEnabled.asStateFlow()

    private val _isAutoIncludeEnabled = MutableStateFlow(prefs.getBoolean("auto_include_cards", true))
    val isAutoIncludeEnabled = _isAutoIncludeEnabled.asStateFlow()

    private val _preferredMicrophoneId = MutableStateFlow(prefs.getInt("preferred_mic_id", -1))
    val preferredMicrophoneId = _preferredMicrophoneId.asStateFlow()

    private val _lastSelectedSpeakerUuid = MutableStateFlow(prefs.getString("last_speaker_uuid", null))
    val lastSelectedSpeakerUuid = _lastSelectedSpeakerUuid.asStateFlow()

    fun setAutoSaveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_save", enabled).apply()
        _isAutoSaveEnabled.value = enabled
    }

    fun setAutoIncludeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_include_cards", enabled).apply()
        _isAutoIncludeEnabled.value = enabled
    }

    fun setPreferredMicrophoneId(id: Int) {
        prefs.edit().putInt("preferred_mic_id", id).apply()
        _preferredMicrophoneId.value = id
    }

    fun setLastSelectedSpeakerUuid(uuid: String) {
        prefs.edit().putString("last_speaker_uuid", uuid).apply()
        _lastSelectedSpeakerUuid.value = uuid
    }
}
