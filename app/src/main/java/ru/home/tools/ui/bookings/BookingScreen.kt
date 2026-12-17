package ru.home.tools.ui.bookings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.home.tools.container
import ru.home.tools.data.BookingRepository
import ru.home.tools.data.FixationRepository
import ru.home.tools.data.MediaStorage
import ru.home.tools.model.BookingDetails
import ru.home.tools.model.BookingFlow
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.FixationType
import ru.home.tools.model.MediaKind
import ru.home.tools.model.PhotoFixation
import ru.home.tools.model.User
import ru.home.tools.navigation.LocalSnackbar
import ru.home.tools.ui.components.BookingStatusPill
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.CenteredLoading
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.components.UserAvatar
import ru.home.tools.ui.components.datesLabel
import ru.home.tools.ui.components.timeLabel
import ru.home.tools.ui.components.toLocalDate
import ru.home.tools.ui.components.dayHeader
import ru.home.tools.ui.theme.StatusColors

class BookingViewModel(
    private val id: Long,
    private val bookings: BookingRepository,
    private val fixations: FixationRepository,
    private val media: MediaStorage,
) : ViewModel() {
    val details: StateFlow<BookingDetails?> = bookings.details(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun capture(kind: MediaKind) = media.newCapture(if (kind == MediaKind.PHOTO) "jpg" else "mp4")

    fun addFixation(type: FixationType, uri: String, kind: MediaKind) = viewModelScope.launch { fixations.add(id, type, uri, kind) }

    fun removeFixation(fixationId: Long) = viewModelScope.launch { fixations.remove(fixationId) }

    fun move(target: BookingStatus, me: User) = viewModelScope.launch { bookings.changeStatus(id, target, me) }

    companion object {
        fun factory(id: Long) = viewModelFactory { initializer { BookingViewModel(id, container.bookings, container.fixations, container.media) } }
    }
}

private data class PendingCapture(val type: FixationType, val kind: MediaKind, val stored: String)

@Composable
fun BookingScreen(bookingId: Long, me: User, onBack: () -> Unit, onChat: (Long) -> Unit, onListing: (Long) -> Unit) {
    val vm: BookingViewModel = viewModel(key = "booking-$bookingId", factory = BookingViewModel.factory(bookingId))
    val d by vm.details.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingCapture?>(null) }
    var viewing by remember { mutableStateOf<PhotoFixation?>(null) }
    var confirm by remember { mutableStateOf<BookingStatus?>(null) }

    val photo = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        pending?.let { if (ok) vm.addFixation(it.type, it.stored, it.kind) }
        pending = null
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
        pending?.let { if (ok) vm.addFixation(it.type, it.stored, it.kind) }
        pending = null
    }
    fun shoot(type: FixationType, kind: MediaKind) {
        val (uri, stored) = vm.capture(kind)
        pending = PendingCapture(type, kind, stored)
        if (kind == MediaKind.PHOTO) photo.launch(uri) else video.launch(uri)
    }

    val details = d
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Аренда", style = MaterialTheme.typography.titleLarge)
                        if (details != null) Text(details.listing.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
                actions = { if (details != null) IconButton(onClick = { onChat(bookingId) }) { Icon(Icons.AutoMirrored.Outlined.Chat, "Чат") } },
            )
        },
        bottomBar = {
            if (details != null) Actions(details, me, onAction = { target ->
                val blocker = BookingFlow.blocker(details, target)
                when {
                    blocker != null -> scope.launch { snackbar.showSnackbar(blocker) }
                    target == BookingStatus.DECLINED || target == BookingStatus.CANCELLED -> confirm = target
                    else -> vm.move(target, me)
                }
            })
        },
    ) { padding ->
        if (details == null) {
            CenteredLoading(); return@Scaffold
        }
        val other = details.counterpart(me.id)
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ElevatedCard(onClick = { onListing(details.listing.id) }, colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ListingPhoto(details.listing, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(details.booking.datesLabel(), style = MaterialTheme.typography.titleMedium)
                        Text(details.listing.price.totalFor(details.booking.days), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    BookingStatusPill(details.booking.status)
                }
            }
            Steps(details.booking.status)
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(other, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(other.name, style = MaterialTheme.typography.titleMedium)
                        Text((if (details.isOwner(me.id)) "арендатор · " else "владелец · ") + other.addressLine(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BuildingBadge(other.building)
                    if (other.phone != null) IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${other.phone}"))) }) {
                        Icon(Icons.Outlined.Phone, "Позвонить")
                    }
                }
            }

            Text("Фотофиксация", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                Text(
                    "  Снимите инструмент при передаче и при возврате — со всех сторон, с серийным номером. Так любые вопросы о царапинах решаются за минуту.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val status = details.booking.status
            FixationBlock(
                type = FixationType.BEFORE,
                items = details.fixations.filter { it.type == FixationType.BEFORE },
                canAdd = status == BookingStatus.CONFIRMED || status == BookingStatus.ACTIVE,
                hint = if (status == BookingStatus.REQUESTED) "Станет доступно после подтверждения" else null,
                onShoot = { shoot(FixationType.BEFORE, it) },
                onOpen = { viewing = it },
            )
            FixationBlock(
                type = FixationType.AFTER,
                items = details.fixations.filter { it.type == FixationType.AFTER },
                canAdd = status == BookingStatus.ACTIVE,
                hint = if (status == BookingStatus.REQUESTED || status == BookingStatus.CONFIRMED) "Когда инструмент вернут" else null,
                onShoot = { shoot(FixationType.AFTER, it) },
                onOpen = { viewing = it },
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    viewing?.let { f -> MediaViewer(f, onDismiss = { viewing = null }, onDelete = { vm.removeFixation(f.id); viewing = null }) }
    confirm?.let { target ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (target == BookingStatus.DECLINED) "Отклонить заявку?" else "Отменить аренду?") },
            text = { Text("Сосед получит уведомление в чате. Это действие нельзя отменить.") },
            confirmButton = { TextButton(onClick = { vm.move(target, me); confirm = null }) { Text(if (target == BookingStatus.DECLINED) "Отклонить" else "Отменить аренду") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Назад") } },
        )
    }
}

private val stepTitles = listOf("Заявка", "Подтверждение", "Передача", "Возврат")

@Composable
private fun Steps(status: BookingStatus) {
    if (status == BookingStatus.DECLINED || status == BookingStatus.CANCELLED) {
        Surface(color = StatusColors.dangerContainer, shape = MaterialTheme.shapes.medium) {
            Text(
                if (status == BookingStatus.DECLINED) "Владелец отклонил заявку" else "Аренда отменена",
                color = StatusColors.danger,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth().padding(14.dp),
            )
        }
        return
    }
    val done = when (status) {
        BookingStatus.REQUESTED -> 1
        BookingStatus.CONFIRMED -> 2
        BookingStatus.ACTIVE -> 3
        BookingStatus.COMPLETED -> 4
        else -> 0
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        stepTitles.forEachIndexed { i, title ->
            val reached = i < done
            val current = i == done - 1 && status != BookingStatus.COMPLETED
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(2.dp).background(if (i == 0) Color.Transparent else if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (reached && !current) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = if (reached) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.weight(1f).height(2.dp).background(if (i == stepTitles.lastIndex) Color.Transparent else if (i < done - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun FixationBlock(
    type: FixationType,
    items: List<PhotoFixation>,
    canAdd: Boolean,
    hint: String?,
    onShoot: (MediaKind) -> Unit,
    onOpen: (PhotoFixation) -> Unit,
) {
    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(type.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(if (items.isEmpty()) "нет снимков" else "${items.size} шт.", style = MaterialTheme.typography.labelMedium, color = if (items.isEmpty()) StatusColors.danger else StatusColors.free)
            }
            if (items.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { f ->
                        Box(Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)).clickable { onOpen(f) }) {
                            if (f.kind == MediaKind.PHOTO) {
                                AsyncImage(MediaStorage.model(f.uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.inverseSurface), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.PlayCircle, null, tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                            Text(
                                f.timestamp.timeLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
            if (canAdd) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onShoot(MediaKind.PHOTO) }) {
                        Icon(Icons.Outlined.PhotoCamera, null, Modifier.size(18.dp)); Text("  Фото")
                    }
                    OutlinedButton(onClick = { onShoot(MediaKind.VIDEO) }) {
                        Icon(Icons.Outlined.Videocam, null, Modifier.size(18.dp)); Text("  Видео")
                    }
                }
            } else if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MediaViewer(f: PhotoFixation, onDismiss: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    if (f.kind == MediaKind.VIDEO) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Видео · ${f.type.title.lowercase()}") },
            text = { Text("Записано ${f.timestamp.toLocalDate().dayHeader().lowercase()} в ${f.timestamp.timeLabel()}") },
            confirmButton = {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(f.uri), "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    onDismiss()
                }) { Text("Открыть") }
            },
            dismissButton = { TextButton(onClick = onDelete) { Text("Удалить") } },
        )
        return
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column {
                AsyncImage(MediaStorage.model(f.uri), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(Color.Black))
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${f.type.title} · ${f.timestamp.toLocalDate().dayHeader()}, ${f.timestamp.timeLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    TextButton(onClick = onDelete) { Text("Удалить") }
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }
            }
        }
    }
}

@Composable
private fun Actions(d: BookingDetails, me: User, onAction: (BookingStatus) -> Unit) {
    val allowed = BookingFlow.allowed(d, me.id)
    if (allowed.isEmpty()) return
    Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val secondary = allowed.filter { it == BookingStatus.DECLINED || it == BookingStatus.CANCELLED }
            val primary = allowed - secondary.toSet()
            secondary.forEach { t ->
                OutlinedButton(onClick = { onAction(t) }, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text(if (t == BookingStatus.DECLINED) "Отклонить" else if (d.booking.status == BookingStatus.REQUESTED) "Отменить заявку" else "Отменить")
                }
            }
            primary.forEach { t ->
                Button(onClick = { onAction(t) }, modifier = Modifier.weight(1.4f).height(50.dp)) {
                    Text(
                        when (t) {
                            BookingStatus.CONFIRMED -> "Подтвердить"
                            BookingStatus.ACTIVE -> "Инструмент передан"
                            BookingStatus.COMPLETED -> "Инструмент вернули"
                            else -> t.title
                        },
                    )
                }
            }
        }
    }
}
