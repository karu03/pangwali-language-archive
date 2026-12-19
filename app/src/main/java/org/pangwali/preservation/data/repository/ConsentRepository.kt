package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.ConsentDao
import org.pangwali.preservation.data.db.ConsentEntity
import kotlinx.coroutines.flow.Flow

class ConsentRepository(private val consentDao: ConsentDao) {
    val allConsents: Flow<List<ConsentEntity>> = consentDao.getAllConsents()
    suspend fun insertConsent(consent: ConsentEntity) = consentDao.insertConsent(consent)
}
