package org.pangwali.preservation.data

import org.pangwali.preservation.data.db.ContributorDao
import org.pangwali.preservation.data.db.ContributorEntity
import org.pangwali.preservation.utils.BhasaSetuIdGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class ContributorManager(private val contributorDao: ContributorDao) {

    private val _currentContributor = MutableStateFlow<ContributorEntity?>(null)
    val currentContributor = _currentContributor.asStateFlow()
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized = _isInitialized.asStateFlow()

    suspend fun resolveContributor() {
        if (_isInitialized.value) return
        val existing = contributorDao.getSelf()
        _currentContributor.value = existing
        _isInitialized.value = true
    }

    suspend fun createProfile(name: String, village: String, role: String? = null): ContributorEntity {
        contributorDao.getSelf()?.let { existing ->
            _currentContributor.value = existing
            _isInitialized.value = true
            return existing
        }
        val code = BhasaSetuIdGenerator.generateContributorId(1)
        val contributor = ContributorEntity(
            uuid = UUID.randomUUID().toString(),
            contributorCode = code,
            name = name,
            village = village,
            role = role
        )
        contributorDao.insertContributor(contributor)
        _currentContributor.value = contributor
        _isInitialized.value = true
        return contributor
    }
}
