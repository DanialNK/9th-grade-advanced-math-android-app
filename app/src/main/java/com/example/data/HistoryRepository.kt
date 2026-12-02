package com.example.data

import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val historyDao: HistoryDao) {
    val allHistory: Flow<List<HistoryEntry>> = historyDao.observeAll()

    fun observeModule(module: HistoryModule): Flow<List<HistoryEntry>> =
        historyDao.observeByModule(module.name)

    suspend fun saveEntry(module: HistoryModule, expression: String, result: String) {
        historyDao.insert(
            HistoryEntry(
                module = module.name,
                expression = expression,
                result = result,
            )
        )
    }

    suspend fun deleteEntry(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearModule(module: HistoryModule) {
        historyDao.clearByModule(module.name)
    }

    suspend fun clearAll() {
        historyDao.clearAll()
    }
}
