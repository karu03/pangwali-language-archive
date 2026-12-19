package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.PromptDao
import org.pangwali.preservation.data.db.PromptEntity
import kotlinx.coroutines.flow.Flow

class PromptRepository(private val promptDao: PromptDao) {
    val allPrompts: Flow<List<PromptEntity>> = promptDao.getAllPrompts()

    suspend fun insertPrompt(prompt: PromptEntity) {
        promptDao.insertPrompt(prompt)
    }

    suspend fun getPromptByUuid(uuid: String): PromptEntity? {
        return promptDao.getPromptByUuid(uuid)
    }
    
    // Default research prompts
    suspend fun seedDefaultPrompts() {
        val defaults = listOf(
            PromptEntity(text = "तुम कहाँ जा रहे हो?", category = "Conversation", topic = "Greeting", expectedSachConcept = "तूँ काईं गोता असां?"),
            PromptEntity(text = "मैं खाना खा रहा हूँ।", category = "Daily Life", topic = "Action", expectedSachConcept = "मीं खाणा खादा असां।"),
            PromptEntity(text = "आपका नाम क्या है?", category = "Information", topic = "Intro", expectedSachConcept = "तेरा नां के असा?"),
            PromptEntity(text = "कल बारिश हुई थी।", category = "Weather", topic = "Past", expectedSachConcept = "काल झड़ी लगी थी।"),
            PromptEntity(text = "यह रास्ता कहाँ जाता है?", category = "Direction", topic = "Travel", expectedSachConcept = "यो पेड़ा काईं गोता?")
        )
        defaults.forEach { promptDao.insertPrompt(it) }
    }
}
