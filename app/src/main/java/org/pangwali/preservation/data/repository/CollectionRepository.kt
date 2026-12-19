package org.pangwali.preservation.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.pangwali.preservation.data.db.*
import org.pangwali.preservation.utils.CsvParser

class CollectionRepository(
    private val collectionDao: CollectionDao,
    private val recordingDao: RecordingDao
) {
    val allCollections: Flow<List<CollectionEntity>> = collectionDao.getAllCollections()

    val allCollectionsWithProgress: Flow<List<CollectionProgressSummary>> =
        combine(allCollections, recordingDao.getAllRecordings()) { collections, recordings ->
            collections.map { collection ->
                val cards = collectionDao.getCardsListForCollection(collection.uuid)
                val progressList = collectionDao.getProgressListForCollection(collection.uuid)
                val progressMap = progressList.associateBy { it.cardId }

                val collectionRecordings = recordings.filter { it.collectionId == collection.uuid }
                val recordedCardIds = collectionRecordings.mapNotNull { it.cardId }.toSet()
                val totalAudioDurationMs = collectionRecordings.sumOf { it.durationMs ?: 0L }

                val askedCount = cards.count { progressMap[it.uuid]?.decision == CardDecision.ASKED }
                val notAskedCount = cards.count { progressMap[it.uuid]?.decision == CardDecision.NOT_ASKED }
                val pendingCount = cards.size - askedCount - notAskedCount

                CollectionProgressSummary(
                    collection = collection,
                    totalCards = cards.size,
                    askedCount = askedCount,
                    notAskedCount = notAskedCount,
                    pendingCount = pendingCount,
                    totalAudioDurationMs = totalAudioDurationMs,
                    recordedCardIds = recordedCardIds
                )
            }
        }

    fun getCardsForCollection(collectionId: String): Flow<List<CollectionCardEntity>> {
        return collectionDao.getCardsForCollection(collectionId)
    }

    fun getProgressForCollection(collectionId: String): Flow<List<CardProgressEntity>> {
        return collectionDao.getProgressForCollection(collectionId)
    }

    fun getCollectionProgressSummary(collectionId: String): Flow<CollectionProgressSummary?> {
        return combine(
            collectionDao.getAllCollections(),
            collectionDao.getCardsForCollection(collectionId),
            collectionDao.getProgressForCollection(collectionId),
            recordingDao.getAllRecordings()
        ) { collections, cards, progressList, recordings ->
            val collection = collections.find { it.uuid == collectionId } ?: return@combine null
            val progressMap = progressList.associateBy { it.cardId }

            val collectionRecordings = recordings.filter { it.collectionId == collectionId }
            val recordedCardIds = collectionRecordings.mapNotNull { it.cardId }.toSet()
            val totalAudioDurationMs = collectionRecordings.sumOf { it.durationMs ?: 0L }

            val askedCount = cards.count { progressMap[it.uuid]?.decision == CardDecision.ASKED }
            val notAskedCount = cards.count { progressMap[it.uuid]?.decision == CardDecision.NOT_ASKED }
            val pendingCount = cards.size - askedCount - notAskedCount

            CollectionProgressSummary(
                collection = collection,
                totalCards = cards.size,
                askedCount = askedCount,
                notAskedCount = notAskedCount,
                pendingCount = pendingCount,
                totalAudioDurationMs = totalAudioDurationMs,
                recordedCardIds = recordedCardIds
            )
        }
    }

    suspend fun importCsvCollection(context: Context, uri: Uri, customName: String? = null): CollectionEntity {
        val (collection, cards) = CsvParser.parseToCollection(context, uri, customName)
        collectionDao.insertCollection(collection)
        collectionDao.insertCards(cards)
        return collection
    }

    suspend fun updateCardDecision(collectionId: String, cardId: String, decision: CardDecision) {
        val progress = CardProgressEntity(
            collectionId = collectionId,
            cardId = cardId,
            decision = decision,
            updatedAt = System.currentTimeMillis()
        )
        collectionDao.upsertCardProgress(progress)
    }

    suspend fun renameCollection(collectionId: String, newName: String) {
        if (newName.isNotBlank()) {
            collectionDao.renameCollection(collectionId, newName.trim())
        }
    }

    suspend fun deleteCollection(collectionId: String) {
        // Safe deletion: removes collection metadata, cards, and card progress from DB
        // Does NOT delete associated audio recordings on disk or in master recording tables!
        collectionDao.deleteCardsForCollection(collectionId)
        collectionDao.deleteProgressForCollection(collectionId)
        collectionDao.deleteCollectionByUuid(collectionId)
    }
}
