package dev.dickey.drpepper.data

import kotlinx.coroutines.flow.Flow

class PepperRepository(private val dao: PepperDao) {
    val entries: Flow<List<PepperEntry>> = dao.observeAll()

    suspend fun count(): Int = dao.count()
    suspend fun all(): List<PepperEntry> = dao.all()
    suspend fun add(draft: EntryDraft) { dao.insert(draft.toEntry()) }
    suspend fun addAll(drafts: List<EntryDraft>) {
        if (drafts.isEmpty()) return
        dao.insertAll(drafts.map { it.toEntry() })
    }
    suspend fun update(entry: PepperEntry) = dao.update(entry)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.deleteAll()
}