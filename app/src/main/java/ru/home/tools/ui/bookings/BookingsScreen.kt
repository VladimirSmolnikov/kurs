package ru.home.tools.ui.bookings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.home.tools.container
import ru.home.tools.data.BookingRepository
import ru.home.tools.model.BookingDetails
import ru.home.tools.model.User
import ru.home.tools.ui.components.BookingStatusPill
import ru.home.tools.ui.components.EmptyState
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.components.Pill
import ru.home.tools.ui.components.datesLabel
import ru.home.tools.ui.theme.StatusColors

data class BookingsUiState(
    val renting: List<BookingDetails> = emptyList(),
    val lending: List<BookingDetails> = emptyList(),
)

class BookingsViewModel(bookings: BookingRepository, me: User) : ViewModel() {
    val state: StateFlow<BookingsUiState> = bookings.forUser(me.id).map { all ->
        // open rentals first (nearest dates on top), then history
        val order = compareBy<BookingDetails>({ !it.booking.status.isOpen }, { it.booking.start?.toEpochDay() ?: Long.MAX_VALUE })
        BookingsUiState(
            renting = all.filter { it.renter.id == me.id }.sortedWith(order),
            lending = all.filter { it.owner.id == me.id }.sortedWith(order),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookingsUiState())

    companion object {
        fun factory(me: User) = viewModelFactory { initializer { BookingsViewModel(container.bookings, me) } }
    }
}

@Composable
fun BookingsScreen(me: User, onOpen: (Long) -> Unit, onChat: (Long) -> Unit) {
    val vm: BookingsViewModel = viewModel(factory = BookingsViewModel.factory(me))
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val list = if (tab == 0) s.renting else s.lending

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Мои аренды", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 12.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            SegmentedButton(selected = tab == 0, onClick = { tab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Я арендую · ${s.renting.size}") }
            SegmentedButton(selected = tab == 1, onClick = { tab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                val incoming = s.lending.count { it.booking.status == ru.home.tools.model.BookingStatus.REQUESTED }
                Text(if (incoming > 0) "Мне арендуют · $incoming новых" else "Мне арендуют · ${s.lending.size}")
            }
        }
        if (list.isEmpty()) {
            EmptyState(
                Icons.Outlined.EventBusy,
                if (tab == 0) "Вы пока ничего не брали" else "У вас пока не арендовали",
                if (tab == 0) "Найдите инструмент в каталоге — соседи рядом." else "Выставите инструмент, который лежит без дела, — соседям пригодится.",
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.booking.id }) { d -> BookingCard(d, me, onClick = { onOpen(d.booking.id) }, onChat = { onChat(d.booking.id) }) }
            }
        }
    }
}

@Composable
private fun BookingCard(d: BookingDetails, me: User, onClick: () -> Unit, onChat: () -> Unit) {
    val other = d.counterpart(me.id)
    ElevatedCard(onClick = onClick, colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(12.dp)) {
            ListingPhoto(d.listing, Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(d.listing.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    BookingStatusPill(d.booking.status)
                }
                Meta(Icons.Outlined.CalendarMonth, d.booking.datesLabel())
                Meta(Icons.Outlined.Person, (if (d.isOwner(me.id)) "Арендатор: " else "Владелец: ") + other.name + " · " + other.building.title)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (d.missingPhoto) Pill("Фото не сделано", StatusColors.dangerContainer, StatusColors.danger, icon = Icons.Outlined.NoPhotography)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onChat, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(16.dp))
                        Text(if (d.isOwner(me.id)) "  Арендатору" else "  Владельцу")
                    }
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Text("  $text", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
