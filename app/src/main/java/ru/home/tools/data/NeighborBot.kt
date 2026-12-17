package ru.home.tools.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.MessageEntity
import ru.home.tools.model.BookingStatus
import kotlin.random.Random

/**
 * Offline demo only: the app has no server, so demo neighbours answer by themselves
 * a couple of seconds after you write to them. Real registered users never get auto replies.
 */
class NeighborBot(
    private val db: AppDatabase,
    private val session: SessionStore,
    private val scope: CoroutineScope,
) {
    fun onMessage(chatId: Long, senderId: Long, text: String) {
        scope.launch {
            if (!session.neighborsReply.first()) return@launch
            val booking = db.bookings().get(chatId) ?: return@launch
            val listing = db.listings().get(booking.listingId) ?: return@launch
            val fromRenter = senderId == booking.renterId
            val other = db.users().get(if (fromRenter) listing.ownerId else booking.renterId) ?: return@launch
            if (!other.demo || other.id == senderId) return@launch
            delay(Random.nextLong(1_800, 3_600))
            val answer = reply(text.lowercase(), BookingStatus.valueOf(booking.status), ownerAnswers = fromRenter)
            db.messages().insert(MessageEntity(chatId = chatId, senderId = other.id, text = answer, timestamp = System.currentTimeMillis()))
        }
    }

    private fun reply(text: String, status: BookingStatus, ownerAnswers: Boolean): String = when {
        "спасиб" in text -> "Пожалуйста! Обращайтесь, если что."
        "верн" in text -> if (ownerAnswers) "Хорошо, жду. Напишите, когда будете подходить." else "Да, верну вовремя, не переживайте."
        "свобод" in text || "можно" in text -> if (ownerAnswers) "Да, свободен. Могу передать вечером после 19:00 у подъезда." else "Отлично, спасибо!"
        "когда" in text || "во сколько" in text || "время" in text -> "Давайте в 19:30 у моего подъезда?"
        status == BookingStatus.REQUESTED && ownerAnswers -> "Увидел заявку — подтвержу чуть позже, сейчас на работе."
        ownerAnswers -> OWNER.random()
        else -> RENTER.random()
    }

    private companion object {
        val OWNER = listOf("Добрый вечер! Да, всё в силе.", "Хорошо, договорились.", "Отлично, тогда до встречи у подъезда.")
        val RENTER = listOf("Спасибо, заберу как договорились.", "Отлично, тогда до встречи!", "Понял, буду аккуратен.")
    }
}
