package ru.home.tools.ui.listing

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import ru.home.tools.container
import ru.home.tools.data.BookingRepository
import ru.home.tools.data.ListingRepository
import ru.home.tools.model.Availability
import ru.home.tools.model.Booking
import ru.home.tools.model.DayState
import ru.home.tools.model.ListingCard
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.Price
import ru.home.tools.model.User
import ru.home.tools.navigation.LocalSnackbar
import ru.home.tools.ui.components.AvailabilityPill
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.CenteredLoading
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.components.ListingStatusPill
import ru.home.tools.ui.components.Pill
import ru.home.tools.ui.components.UserAvatar
import ru.home.tools.ui.components.YardMap
import ru.home.tools.ui.components.weekdayShort
import ru.home.tools.ui.theme.StatusColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class ListingUiState(val card: ListingCard? = null, val bookings: List<Booking> = emptyList(), val loaded: Boolean = false)

class ListingViewModel(
    private val listingId: Long,
    private val listings: ListingRepository,
    private val bookings: BookingRepository,
) : ViewModel() {
    val state: StateFlow<ListingUiState> = combine(listings.card(listingId), listings.bookingsOf(listingId)) { c, b -> ListingUiState(c, b, true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListingUiState())

    suspend fun openChat(me: User): Long = bookings.chatFor(listingId, me.id)

    suspend fun rent(me: User, start: LocalDate, end: LocalDate): Long = bookings.request(listingId, me, start, end)

    fun setStatus(status: ListingStatus) = viewModelScope.launch { listings.setStatus(listingId, status) }

    companion object {
        fun factory(id: Long) = viewModelFactory { initializer { ListingViewModel(id, container.listings, container.bookings) } }
    }
}

@Composable
fun ListingScreen(
    listingId: Long,
    me: User,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onChat: (Long) -> Unit,
    onBooked: (Long) -> Unit,
) {
    val vm: ListingViewModel = viewModel(key = "listing-$listingId", factory = ListingViewModel.factory(listingId))
    val s by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Pair<LocalDate, LocalDate>?>(null) }
    var hideDialog by remember { mutableStateOf(false) }

    val card = s.card
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Объявление") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
                actions = {
                    if (card != null) {
                        IconButton(onClick = {
                            val text = "${card.listing.title} — ${card.listing.price.label}. Забрать в ${card.owner.building.title}, подъезд ${card.owner.entrance}. Приложение «У соседа»."
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                        }) { Icon(Icons.Outlined.Share, "Поделиться") }
                        if (card.owner.id == me.id) IconButton(onClick = { onEdit(listingId) }) { Icon(Icons.Outlined.Edit, "Редактировать") }
                    }
                },
            )
        },
        bottomBar = {
            if (card != null) BottomActions(
                card = card,
                me = me,
                onChat = { scope.launch { onChat(vm.openChat(me)) } },
                onRent = { picking = true },
                onEdit = { onEdit(listingId) },
                onToggle = {
                    vm.setStatus(if (card.listing.status == ListingStatus.PUBLISHED) ListingStatus.PAUSED else ListingStatus.PUBLISHED)
                },
                onModerate = { hideDialog = true },
            )
        },
    ) { padding ->
        if (card == null) {
            if (s.loaded) Text("Объявление удалено", Modifier.padding(padding).padding(24.dp)) else CenteredLoading()
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Gallery(card)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (card.listing.status == ListingStatus.PUBLISHED) AvailabilityPill(card.busyToday) else ListingStatusPill(card.listing.status)
                    Pill(card.listing.category.title, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Column {
                    Text(card.listing.title, style = MaterialTheme.typography.headlineSmall)
                    Text(card.listing.price.label, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                }
                OwnerCard(card.owner, me)
                if (card.listing.description.isNotBlank()) Text(card.listing.description, style = MaterialTheme.typography.bodyLarge)
                HorizontalDivider()
                Text("Доступность на две недели", style = MaterialTheme.typography.titleMedium)
                AvailabilityStrip(s.bookings)
                Text("Где забрать", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    YardMap(card.owner.building, me.building, Modifier.fillMaxWidth().height(170.dp).padding(10.dp))
                    Text(
                        if (card.owner.building == me.building) "${card.owner.building.title}, подъезд ${card.owner.entrance} — это ваш корпус"
                        else "${card.owner.building.title}, подъезд ${card.owner.entrance} · ~${me.building.minutesTo(card.owner.building)} мин пешком через двор",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (picking && card != null) {
        RangePickerDialog(
            bookings = s.bookings,
            onDismiss = { picking = false },
            onPicked = { a, b -> picking = false; confirm = a to b },
        )
    }
    confirm?.let { (start, end) ->
        val days = (end.toEpochDay() - start.toEpochDay() + 1).toInt()
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Отправить заявку?") },
            text = {
                Text(
                    "${card?.listing?.title}\n${BookingRepository.range(start, end)} · ${card?.listing?.price?.totalFor(days)}\n\n" +
                        "${card?.owner?.name} увидит заявку и подтвердит её в чате.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    scope.launch {
                        val id = vm.rent(me, start, end)
                        snackbar.showSnackbar("Заявка отправлена владельцу")
                        onBooked(id)
                    }
                }) { Text("Отправить") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
        )
    }
    if (hideDialog && card != null) {
        val hidden = card.listing.status == ListingStatus.BLOCKED
        AlertDialog(
            onDismissRequest = { hideDialog = false },
            title = { Text(if (hidden) "Вернуть объявление?" else "Скрыть объявление?") },
            text = { Text(if (hidden) "Объявление снова появится в каталоге." else "Объявление пропадёт из каталога для всех жильцов. Владелец увидит пометку «скрыто модерацией».") },
            confirmButton = {
                TextButton(onClick = { hideDialog = false; vm.setStatus(if (hidden) ListingStatus.PUBLISHED else ListingStatus.BLOCKED) }) { Text(if (hidden) "Вернуть" else "Скрыть") }
            },
            dismissButton = { TextButton(onClick = { hideDialog = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun Gallery(card: ListingCard) {
    val count = card.listing.photos.size.coerceAtLeast(1)
    val pager = rememberPagerState { count }
    Box {
        HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(4f / 3f)) { page ->
            ListingPhoto(card.listing, Modifier.fillMaxSize(), index = page)
        }
        if (count > 1) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(count) { i ->
                    Box(Modifier.size(if (i == pager.currentPage) 8.dp else 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i == pager.currentPage) 1f else 0.6f)))
                }
            }
        }
    }
}

@Composable
private fun OwnerCard(owner: User, me: User) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(owner, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (owner.id == me.id) "${owner.name} (вы)" else owner.name, style = MaterialTheme.typography.titleMedium)
                Text("подъезд ${owner.entrance} · сосед с ${owner.registeredYear} года", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BuildingBadge(owner.building, large = true)
        }
    }
}

@Composable
private fun AvailabilityStrip(bookings: List<Booking>) {
    val days = remember(bookings) { Availability.strip(bookings, LocalDate.now(), 14) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(days) { (date, state) ->
            val (bg, fg) = when (state) {
                DayState.FREE -> StatusColors.freeContainer to StatusColors.free
                DayState.BUSY -> StatusColors.busyContainer to StatusColors.busy
                DayState.PAST -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.outline
            }
            Column(
                Modifier
                    .width(46.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(bg)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(date.weekdayShort(), style = MaterialTheme.typography.labelSmall, color = fg)
                Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = fg)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Legend(StatusColors.free, "свободно")
        Legend(StatusColors.busy, "занято")
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text("  $text", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BottomActions(
    card: ListingCard,
    me: User,
    onChat: () -> Unit,
    onRent: () -> Unit,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onModerate: () -> Unit,
) {
    Surface(tonalElevation = 0.dp, shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val mine = card.owner.id == me.id
            when {
                mine -> {
                    OutlinedButton(onClick = onToggle, modifier = Modifier.weight(1f).height(50.dp), enabled = card.listing.status != ListingStatus.BLOCKED) {
                        Text(if (card.listing.status == ListingStatus.PUBLISHED) "Снять с публикации" else "Опубликовать")
                    }
                    Button(onClick = onEdit, modifier = Modifier.weight(1f).height(50.dp)) { Text("Редактировать") }
                }
                me.isAdmin -> {
                    OutlinedButton(onClick = onChat, modifier = Modifier.weight(1f).height(50.dp)) { Text("Написать") }
                    Button(onClick = onModerate, modifier = Modifier.weight(1f).height(50.dp)) {
                        Text(if (card.listing.status == ListingStatus.BLOCKED) "Вернуть в каталог" else "Скрыть")
                    }
                }
                else -> {
                    OutlinedButton(onClick = onChat, modifier = Modifier.weight(1f).height(50.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Написать")
                    }
                    Button(onClick = onRent, modifier = Modifier.weight(1f).height(50.dp), enabled = card.listing.status == ListingStatus.PUBLISHED) {
                        Text(if (card.listing.price == Price.Free) "Взять" else "Арендовать")
                    }
                }
            }
        }
    }
}

@Composable
private fun RangePickerDialog(bookings: List<Booking>, onDismiss: () -> Unit, onPicked: (LocalDate, LocalDate) -> Unit) {
    val busy = remember(bookings) { Availability.busyDays(bookings) }
    val today = LocalDate.now()
    val state = rememberDateRangePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                return !d.isBefore(today) && d !in busy && d.isBefore(today.plusDays(60))
            }

            override fun isSelectableYear(year: Int) = year >= today.year
        },
    )
    val start = state.selectedStartDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
    val end = (state.selectedEndDateMillis ?: state.selectedStartDateMillis)?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
    val valid = start != null && end != null && Availability.isRangeFree(bookings, start, end)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPicked(start!!, end!!) }, enabled = valid) { Text("Выбрать") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) {
        DateRangePicker(
            state = state,
            title = { Text("Когда нужен инструмент", Modifier.padding(start = 24.dp, top = 16.dp)) },
            headline = {
                Text(
                    when {
                        start == null -> "Выберите даты"
                        !valid -> "В диапазоне есть занятые дни"
                        else -> BookingRepository.range(start, end)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 24.dp, bottom = 12.dp),
                )
            },
            showModeToggle = false,
            modifier = Modifier.weight(1f),
        )
    }
}
