package ru.home.tools.data

import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.PhotoFixationEntity
import ru.home.tools.model.FixationType
import ru.home.tools.model.MediaKind

class FixationRepository(private val db: AppDatabase) {

    suspend fun add(bookingId: Long, type: FixationType, uri: String, kind: MediaKind) {
        db.fixations().insert(
            PhotoFixationEntity(bookingId = bookingId, type = type.name, uri = uri, kind = kind.name, timestamp = System.currentTimeMillis()),
        )
    }

    suspend fun remove(id: Long) = db.fixations().delete(id)
}
