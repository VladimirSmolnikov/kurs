package ru.home.tools.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.home.tools.AppContainer
import ru.home.tools.container
import ru.home.tools.model.BookingDetails
import ru.home.tools.model.Building
import ru.home.tools.model.EntranceCode
import ru.home.tools.model.ListingCard
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.User
import ru.home.tools.model.UserStatus
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.components.ListingStatusPill
import ru.home.tools.ui.components.Pill
import ru.home.tools.ui.components.UserAvatar
import ru.home.tools.ui.theme.StatusColors

data class AdminUiState(
    val listings: List<ListingCard> = emptyList(),
    val users: List<User> = emptyList(),
    val codes: List<EntranceCode> = emptyList(),
    val bookings: List<BookingDetails> = emptyList(),
)

class AdminViewModel(private val c: AppContainer) : ViewModel() {
    val state: StateFlow<AdminUiState> = combine(c.listings.cards(), c.users.observeAll(), c.users.codes(), c.bookings.allDetails()) { l, u, codes, b ->
        AdminUiState(l.sortedBy { it.listing.status != ListingStatus.BLOCKED }, u, codes, b)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminUiState())

    fun setListing(id: Long, status: ListingStatus) = viewModelScope.launch { c.listings.setStatus(id, status) }
    fun setBlocked(id: Long, blocked: Boolean) = viewModelScope.launch { c.users.setBlocked(id, blocked) }

    companion object {
        val Factory = viewModelFactory { initializer { AdminViewModel(container) } }
    }
}

@Composable
fun AdminScreen(me: User, onBack: () -> Unit, onOpenListing: (Long) -> Unit) {
    val vm: AdminViewModel = viewModel(factory = AdminViewModel.Factory)
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var hide by remember { mutableStateOf<ListingCard?>(null) }
    var block by remember { mutableStateOf<User?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Панель администратора") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад в профиль") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("${s.users.count { it.status == UserStatus.ACTIVE }}", "жильцов", Modifier.weight(1f))
                StatBox("${s.listings.count { it.listing.status == ListingStatus.PUBLISHED }}", "в каталоге", Modifier.weight(1f))
                StatBox("${s.bookings.count { it.booking.status.isOpen }}", "аренд в работе", Modifier.weight(1f))
            }
            PrimaryTabRow(selectedTabIndex = tab, modifier = Modifier.padding(top = 12.dp)) {
                listOf("Объявления", "Жильцы", "Коды").forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(s.listings, key = { it.listing.id }) { card ->
                        val blocked = card.listing.status == ListingStatus.BLOCKED
                        ListItem(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            leadingContent = { ListingPhoto(card.listing, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))) },
                            headlineContent = { Text(card.listing.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Column {
                                    Text("${card.owner.name} · ${card.owner.building.title}", maxLines = 1)
                                    ListingStatusPill(card.listing.status, Modifier.padding(top = 4.dp))
                                }
                            },
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    TextButton(onClick = { onOpenListing(card.listing.id) }) { Text("Открыть") }
                                    OutlinedButton(onClick = { hide = card }) { Text(if (blocked) "Вернуть" else "Скрыть") }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                        )
                    }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(s.users, key = { it.id }) { u ->
                        val blocked = u.status == UserStatus.BLOCKED
                        ListItem(
                            leadingContent = { UserAvatar(u, 44.dp) },
                            headlineContent = { Text(u.name + if (u.id == me.id) " (вы)" else "") },
                            supportingContent = {
                                Column {
                                    Text("${u.login} · ${u.addressLine()}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (u.isAdmin) Pill("администратор", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        if (blocked) Pill("заблокирован", StatusColors.dangerContainer, StatusColors.danger)
                                    }
                                }
                            },
                            trailingContent = {
                                if (u.id != me.id && !u.isAdmin) OutlinedButton(onClick = { block = u }) { Text(if (blocked) "Разблок." else "Блок.") }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                        )
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text(
                            "Коды подъездов выдаются жильцам для регистрации. Код определяет корпус и подъезд, поэтому посторонний зарегистрироваться не сможет.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(Building.entries) { b ->
                        ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BuildingBadge(b, large = true)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    s.codes.filter { it.building == b }.forEach { code ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                                            Text("подъезд ${code.entrance} · ${code.code}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    hide?.let { card ->
        val blocked = card.listing.status == ListingStatus.BLOCKED
        AlertDialog(
            onDismissRequest = { hide = null },
            title = { Text(if (blocked) "Вернуть в каталог?" else "Скрыть объявление?") },
            text = { Text("«${card.listing.title}» — ${card.owner.name}. " + if (blocked) "Объявление снова увидят все жильцы." else "Объявление пропадёт из каталога, владелец увидит пометку «скрыто модерацией».") },
            confirmButton = {
                TextButton(onClick = { vm.setListing(card.listing.id, if (blocked) ListingStatus.PUBLISHED else ListingStatus.BLOCKED); hide = null }) {
                    Text(if (blocked) "Вернуть" else "Скрыть")
                }
            },
            dismissButton = { TextButton(onClick = { hide = null }) { Text("Отмена") } },
        )
    }
    block?.let { u ->
        val blocked = u.status == UserStatus.BLOCKED
        AlertDialog(
            onDismissRequest = { block = null },
            title = { Text(if (blocked) "Разблокировать ${u.name}?" else "Заблокировать ${u.name}?") },
            text = { Text(if (blocked) "Жилец снова сможет входить в приложение." else "Жилец не сможет войти в приложение, его объявления останутся в каталоге, пока вы их не скроете.") },
            confirmButton = { TextButton(onClick = { vm.setBlocked(u.id, !blocked); block = null }) { Text(if (blocked) "Разблокировать" else "Заблокировать") } },
            dismissButton = { TextButton(onClick = { block = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}
