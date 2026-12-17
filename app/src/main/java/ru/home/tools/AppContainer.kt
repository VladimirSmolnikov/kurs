package ru.home.tools

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.home.tools.data.BookingRepository
import ru.home.tools.data.ChatRepository
import ru.home.tools.data.DemoData
import ru.home.tools.data.FixationRepository
import ru.home.tools.data.ListingRepository
import ru.home.tools.data.MediaStorage
import ru.home.tools.data.NeighborBot
import ru.home.tools.data.SessionStore
import ru.home.tools.data.UserRepository
import ru.home.tools.data.db.AppDatabase

/**
 * Manual dependency injection: the graph is small, so a plain container is enough.
 * ViewModels get their dependencies through factories that read it from the Application.
 */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database = AppDatabase.create(context)
    val session = SessionStore(context)
    private val bot = NeighborBot(database, session, appScope)

    val users = UserRepository(database, session)
    val listings = ListingRepository(database)
    val bookings = BookingRepository(database)
    val chats = ChatRepository(database, bot)
    val fixations = FixationRepository(database)
    val media = MediaStorage(context)

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        appScope.launch {
            DemoData.seedIfNeeded(database, session)
            _ready.value = true
        }
    }
}
