package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.ContributorDao
import org.pangwali.preservation.data.db.ContributorEntity
import kotlinx.coroutines.flow.Flow

class ContributorRepository(private val contributorDao: ContributorDao) {
    val allContributors: Flow<List<ContributorEntity>> = contributorDao.getAllContributors()
    suspend fun getSelf(): ContributorEntity? = contributorDao.getSelf()
    suspend fun insertContributor(contributor: ContributorEntity) = contributorDao.insertContributor(contributor)
    suspend fun getContributorByUuid(uuid: String): ContributorEntity? = contributorDao.getContributorByUuid(uuid)
}
