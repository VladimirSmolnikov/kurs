package ru.home.tools.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.MessageEntity
import ru.home.tools.model.ChatPreview
import ru.home.tools.model.Message

class ChatRepository(private val db: AppDatabase, private val bot: NeighborBot) {

    fun previews(userId: Long): Flow<List<ChatPreview>> = combine(
        db.bookings().observeAll(),
        db.listings().observeAll(),
        db.users().observeAll(),
        db.messages().observeAll(),
    ) { bookings, listings, users, messages ->
        val l = listings.associateBy { it.id }
        val u = users.associateBy { it.id }
        val byChat = messages.groupBy { it.chatId }
        bookings.mapNotNull { b ->
            val listing = l[b.listingId] ?: return@mapNotNull null
            val isRenter = b.renterId == userId
            if (!isRenter && listing.ownerId != userId) return@mapNotNull null
            val chat = byChat[b.id].orEmpty()
            if (chat.isEmpty()) return@mapNotNull null
            val other = u[if (isRenter) listing.ownerId else b.renterId] ?: return@mapNotNull null
            val readAt = if (isRenter) b.renterReadAt else b.ownerReadAt
            ChatPreview(
                booking = b.toModel(),
                listing = listing.toModel(),
                counterpart = other.toModel(),
                lastMessage = chat.last().toModel(),
                unread = chat.count { it.senderId != null && it.senderId != userId && it.timestamp > readAt },
            )
        }.sortedByDescending { it.lastMessage?.timestamp ?: 0 }
    }

    fun unreadTotal(userId: Long): Flow<Int> = previews(userId).map { list -> list.sumOf { it.unread } }

    fun messages(chatId: Long): Flow<List<Message>> = db.messages().observeChat(chatId).map { list -> list.map { it.toModel() } }

    suspend fun send(chatId: Long, senderId: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        db.messages().insert(MessageEntity(chatId = chatId, senderId = senderId, text = clean, timestamp = System.currentTimeMillis()))
        markRead(chatId, senderId)
        bot.onMessage(chatId, senderId, clean)
    }

    suspend fun markRead(chatId: Long, userId: Long) {
        val b = db.bookings().get(chatId) ?: return
        val now = System.currentTimeMillis()
        db.bookings().update(if (b.renterId == userId) b.copy(renterReadAt = now) else b.copy(ownerReadAt = now))
    }
}
