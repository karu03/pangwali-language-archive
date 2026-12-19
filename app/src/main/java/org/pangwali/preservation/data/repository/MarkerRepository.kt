package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.MarkerDao
import org.pangwali.preservation.data.db.MarkerEntity
import kotlinx.coroutines.flow.Flow

class MarkerRepository(private val markerDao: MarkerDao) {
    val allMarkers: Flow<List<MarkerEntity>> = markerDao.getAllMarkers()

    fun getMarkersByRecording(recordingUuid: String): Flow<List<MarkerEntity>> {
        return markerDao.getMarkersByRecording(recordingUuid)
    }

    suspend fun insertMarker(marker: MarkerEntity) {
        markerDao.insertMarker(marker)
    }

    suspend fun deleteMarker(marker: MarkerEntity) {
        markerDao.deleteMarker(marker)
    }
}
