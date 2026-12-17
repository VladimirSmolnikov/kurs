package ru.home.tools.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.launch
import ru.home.tools.AppContainer
import ru.home.tools.container
import ru.home.tools.model.ListingCard
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.User
import ru.home.tools.navigation.LocalSnackbar
import ru.home.tools.ui.components.EmptyState
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.components.ListingStatusPill
import ru.home.tools.ui.components.UserAvatar

// --- My listings ---

class MyListingsViewModel(private val c: AppContainer, me: User) : ViewModel() {
    val listings: StateFlow<List<ListingCard>?> = c.listings.cards()
        .map { list -> list.filter { it.owner.id == me.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setStatus(id: Long, status: ListingStatus) = viewModelScope.launch { c.listings.setStatus(id, status) }
    fun delete(id: Long) = viewModelScope.launch { c.listings.delete(id) }

    companion object {
        fun factory(me: User) = viewModelFactory { initializer { MyListingsViewModel(container, me) } }
    }
}

@Composable
fun MyListingsScreen(me: User, onBack: () -> Unit, onOpen: (Long) -> Unit, onEdit: (Long) -> Unit) {
    val vm: MyListingsViewModel = viewModel(factory = MyListingsViewModel.factory(me))
    val list by vm.listings.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<ListingCard?>(null) }
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Мои объявления") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад в профиль") } },
            )
        },
    ) { padding ->
        val items = list ?: return@Scaffold
        if (items.isEmpty()) {
            EmptyState(Icons.Outlined.Inventory2, "Вы ещё ничего не выставили", "Дрель, которая лежит на антресолях, кому-то нужна прямо сейчас.", Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.listing.id }) { card ->
                var menu by remember { mutableStateOf(false) }
                val l = card.listing
                ElevatedCard(onClick = { onOpen(l.id) }, colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ListingPhoto(l, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(l.price.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            ListingStatusPill(l.status)
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Действия") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Редактировать") }, onClick = { menu = false; onEdit(l.id) })
                                if (l.status != ListingStatus.BLOCKED) DropdownMenuItem(
                                    text = { Text(if (l.status == ListingStatus.PUBLISHED) "Снять с публикации" else "Опубликовать") },
                                    onClick = {
                                        menu = false
                                        val next = if (l.status == ListingStatus.PUBLISHED) ListingStatus.PAUSED else ListingStatus.PUBLISHED
                                        vm.setStatus(l.id, next)
                                        scope.launch { snackbar.showSnackbar(if (next == ListingStatus.PAUSED) "Объявление снято с публикации" else "Объявление снова в каталоге") }
                                    },
                                )
                                DropdownMenuItem(text = { Text("Удалить", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; deleting = card })
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { card ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить объявление?") },
            text = { Text("«${card.listing.title}» исчезнет вместе с историей аренд и перепиской по нему.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(card.listing.id); deleting = null
                    scope.launch { snackbar.showSnackbar("Объявление удалено") }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } },
        )
    }
}

// --- Rules ---

private val rules = listOf(
    "Арендовать могут только жильцы корпусов 36к1–36к6: регистрация — по коду подъезда.",
    "Инструмент передают из рук в руки — у подъезда или в квартире владельца, по договорённости в чате.",
    "При передаче и при возврате обе стороны фотографируют инструмент в приложении. Без фото «до» аренда не начнётся.",
    "Возвращайте вовремя, чистым и с той же комплектацией — с зарядкой, кейсом и насадками.",
    "Если что-то сломалось — сразу напишите владельцу. Ремонт или компенсацию стороны решают сами.",
    "Бензоинструмент, газовые баллоны и опасные химикаты выставлять нельзя: такие объявления скрывает администратор.",
    "Цена — за сутки. «Договорная» и «Бесплатно» тоже допустимы: многие соседи дают инструмент просто так.",
    "Уважайте соседей: не звоните после 22:00 и не шумите перфоратором в тихие часы (с 19:00 до 9:00 и по выходным).",
)

@Composable
fun RulesText() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rules.forEachIndexed { i, r ->
            Row {
                Box(Modifier.size(24.dp).clip(CircleShape).padding(0.dp), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(8.dp))
                Text(r, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Правила аренды") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад в профиль") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Короткий свод для жильцов ЖК на Болотниковской, 36.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 16.dp))
            RulesText()
        }
    }
}

// --- Edit profile ---

class EditProfileViewModel(private val c: AppContainer) : ViewModel() {
    suspend fun save(me: User, name: String, apartment: String, phone: String, photo: String?) = c.users.updateProfile(me.id, name, apartment, phone, photo)
    suspend fun importPhoto(uri: android.net.Uri) = c.media.importCopy(uri)

    companion object {
        val Factory = viewModelFactory { initializer { EditProfileViewModel(container) } }
    }
}

@Composable
fun EditProfileScreen(me: User, onBack: () -> Unit) {
    val vm: EditProfileViewModel = viewModel(factory = EditProfileViewModel.Factory)
    var name by rememberSaveable { mutableStateOf(me.name) }
    var apartment by rememberSaveable { mutableStateOf(me.apartment.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(me.phone.orEmpty()) }
    var photo by rememberSaveable { mutableStateOf(me.photoUri) }
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { vm.importPhoto(uri)?.let { photo = it } }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Профиль") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
            )
        },
        bottomBar = {
            Button(
                onClick = { scope.launch { vm.save(me, name, apartment, phone, photo); onBack(); snackbar.showSnackbar("Профиль обновлён") } },
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
            ) { Text("Сохранить") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally)) {
                UserAvatar(me.copy(photoUri = photo, name = name.ifBlank { me.name }), 96.dp)
                SmallFloatingActionButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) { Icon(Icons.Outlined.PhotoCamera, "Выбрать фото") }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Имя и фамилия") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(apartment, { apartment = it }, label = { Text("Квартира") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Телефон") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            Text(
                "Корпус и подъезд (${me.addressLine(withApartment = false)}) задаются кодом подъезда при регистрации и не меняются.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
