package ru.home.tools.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import ru.home.tools.container
import ru.home.tools.data.ChatRepository
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.ChatPreview
import ru.home.tools.model.User
import ru.home.tools.ui.components.EmptyState
import ru.home.tools.ui.components.UserAvatar
import ru.home.tools.ui.components.chatListLabel

class ChatsViewModel(chats: ChatRepository, me: User) : ViewModel() {
    val chats: StateFlow<List<ChatPreview>?> = chats.previews(me.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        fun factory(me: User) = viewModelFactory { initializer { ChatsViewModel(container.chats, me) } }
    }
}

@Composable
fun ChatsScreen(me: User, onOpen: (Long) -> Unit) {
    val vm: ChatsViewModel = viewModel(factory = ChatsViewModel.factory(me))
    val chats by vm.chats.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Чаты", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        val list = chats ?: return@Column
        if (list.isEmpty()) {
            EmptyState(Icons.Outlined.Forum, "Переписок пока нет", "Нажмите «Написать» в объявлении — договоритесь с соседом о времени передачи.")
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list, key = { it.booking.id }) { c ->
                ChatRow(c, me, onClick = { onOpen(c.booking.id) })
                HorizontalDivider(Modifier.padding(start = 80.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun ChatRow(c: ChatPreview, me: User, onClick: () -> Unit) {
    val last = c.lastMessage
    val preview = when {
        last == null -> ""
        last.isSystem -> last.text
        last.senderId == me.id -> "Вы: ${last.text}"
        else -> last.text
    }
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        leadingContent = {
            BadgedBox(badge = { if (c.unread > 0) Badge { Text("${c.unread}") } }) { UserAvatar(c.counterpart, 52.dp) }
        },
        headlineContent = {
            Text(c.counterpart.name, style = MaterialTheme.typography.titleMedium)
        },
        supportingContent = {
            Column {
                Text(
                    c.listing.title + if (c.booking.status == BookingStatus.INQUIRY) " · вопрос" else " · ${c.booking.status.title.lowercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    preview,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (c.unread > 0) FontWeight.Medium else FontWeight.Normal,
                    color = if (c.unread > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = { if (last != null) Text(last.timestamp.chatListLabel(), style = MaterialTheme.typography.bodySmall) },
    )
}

