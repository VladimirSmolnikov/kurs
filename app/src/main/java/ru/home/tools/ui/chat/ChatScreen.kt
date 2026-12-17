package ru.home.tools.ui.chat

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.home.tools.container
import ru.home.tools.data.BookingRepository
import ru.home.tools.data.ChatRepository
import ru.home.tools.model.BookingDetails
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.Message
import ru.home.tools.model.User
import ru.home.tools.ui.components.BookingStatusPill
import ru.home.tools.ui.components.UserAvatar
import ru.home.tools.ui.components.datesLabel
import ru.home.tools.ui.components.dayHeader
import ru.home.tools.ui.components.timeLabel
import ru.home.tools.ui.components.toLocalDate

class ChatViewModel(private val chatId: Long, private val me: User, private val chats: ChatRepository, bookings: BookingRepository) : ViewModel() {
    val messages: StateFlow<List<Message>> = chats.messages(chatId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val details: StateFlow<BookingDetails?> = bookings.details(chatId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun send(text: String) = viewModelScope.launch { chats.send(chatId, me.id, text) }
    fun markRead() = viewModelScope.launch { chats.markRead(chatId, me.id) }

    companion object {
        fun factory(chatId: Long, me: User) = viewModelFactory { initializer { ChatViewModel(chatId, me, container.chats, container.bookings) } }
    }
}

/** Items of the chat list: day separators between messages. */
private sealed interface ChatItem {
    data class Day(val label: String) : ChatItem
    data class Msg(val message: Message) : ChatItem
}

@Composable
fun ChatScreen(chatId: Long, me: User, onBack: () -> Unit, onBooking: (Long) -> Unit, onListing: (Long) -> Unit) {
    val vm: ChatViewModel = viewModel(key = "chat-$chatId", factory = ChatViewModel.factory(chatId, me))
    val messages by vm.messages.collectAsStateWithLifecycle()
    val d by vm.details.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(messages.size) {
        vm.markRead()
        if (messages.isNotEmpty()) listState.animateScrollToItem(0)
    }

    val items = buildList<ChatItem> {
        var day: java.time.LocalDate? = null
        messages.forEach { m ->
            val md = m.timestamp.toLocalDate()
            if (md != day) { add(ChatItem.Day(md.dayHeader())); day = md }
            add(ChatItem.Msg(m))
        }
    }.asReversed()

    val details = d
    val other = details?.counterpart(me.id)
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (other != null) Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(other, 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(other.name, style = MaterialTheme.typography.titleMedium)
                                Text("${details.listing.title} · ${other.building.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
                    actions = {
                        if (other?.phone != null) IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${other.phone}"))) }) {
                            Icon(Icons.Outlined.Phone, "Позвонить")
                        }
                    },
                )
                if (details != null) BookingStrip(details, onBooking = { onBooking(chatId) }, onListing = { onListing(details.listing.id) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Сообщение") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = { vm.send(draft); draft = "" },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.size(52.dp),
                ) { Icon(Icons.AutoMirrored.Outlined.Send, "Отправить") }
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            items(items, key = { if (it is ChatItem.Msg) it.message.id else "day-${(it as ChatItem.Day).label}" }) { item ->
                when (item) {
                    is ChatItem.Day -> Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(item.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    is ChatItem.Msg -> Bubble(item.message, mine = item.message.senderId == me.id)
                }
            }
        }
    }
}

@Composable
private fun BookingStrip(d: BookingDetails, onBooking: () -> Unit, onListing: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (d.booking.status == BookingStatus.INQUIRY) {
            Text("Пока только вопрос — даты не выбраны", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = onListing) { Text("Выбрать даты") }
        } else {
            BookingStatusPill(d.booking.status)
            Text("  ${d.booking.datesLabel()}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onBooking) { Text("Открыть аренду") }
        }
    }
}

@Composable
private fun Bubble(m: Message, mine: Boolean) {
    if (m.isSystem) {
        Text(
            m.text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 4.dp),
        )
        return
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (mine) 16.dp else 4.dp, bottomEnd = if (mine) 4.dp else 16.dp),
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(m.text, style = MaterialTheme.typography.bodyLarge)
                Text(
                    m.timestamp.timeLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End).padding(top = 2.dp),
                    color = if (mine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
