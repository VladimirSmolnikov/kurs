package ru.home.tools.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.home.tools.AppContainer
import ru.home.tools.container
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.User
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.UserAvatar

data class ProfileUiState(val activeListings: Int = 0, val rentals: Int = 0, val lent: Int = 0, val botOn: Boolean = true)

class ProfileViewModel(private val c: AppContainer, private val me: User) : ViewModel() {
    val state: StateFlow<ProfileUiState> = combine(c.listings.cards(), c.bookings.forUser(me.id), c.session.neighborsReply) { cards, bookings, bot ->
        val done = bookings.filter { it.booking.status == BookingStatus.ACTIVE || it.booking.status == BookingStatus.COMPLETED }
        ProfileUiState(
            activeListings = cards.count { it.owner.id == me.id && it.listing.status == ListingStatus.PUBLISHED },
            rentals = done.count { it.renter.id == me.id },
            lent = done.count { it.owner.id == me.id },
            botOn = bot,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    val accounts = MutableStateFlow<List<User>>(emptyList())

    fun loadAccounts() = viewModelScope.launch { accounts.value = c.users.demoAccounts().filter { it.status == ru.home.tools.model.UserStatus.ACTIVE } }
    fun switchTo(id: Long) = viewModelScope.launch { c.users.switchTo(id) }
    fun setBot(on: Boolean) = viewModelScope.launch { c.session.setNeighborsReply(on) }
    fun logout() = viewModelScope.launch { c.users.logout() }

    companion object {
        fun factory(me: User) = viewModelFactory { initializer { ProfileViewModel(container, me) } }
    }
}

@Composable
fun ProfileScreen(
    me: User,
    onMyListings: () -> Unit,
    onBookings: () -> Unit,
    onRules: () -> Unit,
    onEdit: () -> Unit,
    onAdmin: () -> Unit,
) {
    val vm: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(me))
    val s by vm.state.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    var logout by remember { mutableStateOf(false) }
    var switching by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Профиль", style = MaterialTheme.typography.headlineLarge)
        ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(me, 72.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(me.name, style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BuildingBadge(me.building)
                        Text("  подъезд ${me.entrance}" + (me.apartment?.let { " · кв. $it" } ?: ""), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (me.phone != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Phone, null, Modifier.padding(end = 4.dp).width(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(me.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (me.isAdmin) Text("Администратор дома", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Редактировать профиль") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("${s.activeListings}", "в каталоге", Modifier.weight(1f))
            Stat("${s.rentals}", "брал(а) у соседей", Modifier.weight(1f))
            Stat("${s.lent}", "дал(а) соседям", Modifier.weight(1f))
        }
        ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
            MenuRow(Icons.Outlined.Inventory2, "Мои объявления", onMyListings)
            HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
            MenuRow(Icons.Outlined.EventAvailable, "Мои аренды", onBookings)
            HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
            MenuRow(Icons.AutoMirrored.Outlined.MenuBook, "Правила аренды", onRules)
            if (me.isAdmin) {
                HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
                MenuRow(Icons.Outlined.AdminPanelSettings, "Панель администратора", onAdmin)
            }
        }
        Text("Демо-режим", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
            ListItem(
                leadingContent = { Icon(Icons.Outlined.SmartToy, null) },
                headlineContent = { Text("Соседи отвечают сами") },
                supportingContent = { Text("Сервера нет, поэтому демо-соседи пишут ответ через пару секунд") },
                trailingContent = { Switch(s.botOn, onCheckedChange = vm::setBot) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            )
            HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
            MenuRow(Icons.Outlined.SwitchAccount, "Войти другим жильцом") { vm.loadAccounts(); switching = true }
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth().clickable { logout = true },
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = MaterialTheme.colorScheme.error)
                Text("   Выйти из аккаунта", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
            }
        }
        Text(
            "Версия 1.0 · работает без интернета",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp, bottom = 24.dp),
        )
    }

    if (logout) {
        AlertDialog(
            onDismissRequest = { logout = false },
            title = { Text("Выйти из аккаунта?") },
            text = { Text("Объявления и переписка останутся на устройстве — войти снова можно по логину и паролю.") },
            confirmButton = { TextButton(onClick = { logout = false; vm.logout() }) { Text("Выйти") } },
            dismissButton = { TextButton(onClick = { logout = false }) { Text("Отмена") } },
        )
    }
    if (switching) {
        AlertDialog(
            onDismissRequest = { switching = false },
            title = { Text("Войти другим жильцом") },
            text = {
                Column {
                    Text("Так можно посмотреть аренду глазами владельца — например, подтвердить свою же заявку.", style = MaterialTheme.typography.bodySmall)
                    accounts.filter { it.id != me.id }.forEach { u ->
                        ListItem(
                            modifier = Modifier.clickable { switching = false; vm.switchTo(u.id) },
                            leadingContent = { UserAvatar(u, 36.dp) },
                            headlineContent = { Text(u.name) },
                            supportingContent = { Text(u.addressLine(withApartment = false) + if (u.isAdmin) " · админ" else "") },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { switching = false }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icon, null) },
        headlineContent = { Text(title) },
        trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    )
}
