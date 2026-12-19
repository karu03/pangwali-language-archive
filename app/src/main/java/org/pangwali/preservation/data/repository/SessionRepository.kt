package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.SessionDao
import org.pangwali.preservation.data.db.SessionEntity
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {
    val allSessions: Flow<List<SessionEntity>> = sessionDao.getAllSessions()

    suspend fun insertSession(session: SessionEntity) {
        sessionDao.insertSession(session)
    }

    suspend fun getSessionByUuid(uuid: String): SessionEntity? {
        return sessionDao.getSessionByUuid(uuid)
    }

    suspend fun deleteSessionByUuid(uuid: String) {
        sessionDao.deleteSessionByUuid(uuid)
    }
}
