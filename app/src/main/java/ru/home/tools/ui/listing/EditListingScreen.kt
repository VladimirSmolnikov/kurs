package ru.home.tools.ui.listing

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.home.tools.container
import ru.home.tools.data.ListingRepository
import ru.home.tools.data.MediaStorage
import ru.home.tools.model.Category
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.Price
import ru.home.tools.model.ToolListing
import ru.home.tools.model.User
import ru.home.tools.navigation.LocalSnackbar
import java.time.LocalDate

enum class PriceMode(val title: String) { PER_DAY("За день"), NEGOTIABLE("Договорная"), FREE("Бесплатно") }

data class ListingForm(
    val id: Long = 0,
    val title: String = "",
    val category: Category = Category.POWER,
    val description: String = "",
    val priceMode: PriceMode = PriceMode.PER_DAY,
    val price: String = "",
    val photos: List<String> = emptyList(),
    val status: ListingStatus = ListingStatus.PUBLISHED,
    val createdAt: LocalDate = LocalDate.now(),
    val showErrors: Boolean = false,
) {
    val titleError get() = if (title.isBlank()) "Как называется инструмент?" else null
    val priceError get() = if (priceMode == PriceMode.PER_DAY && (price.toIntOrNull() ?: 0) <= 0) "Укажите цену за день или выберите «Договорная»" else null
    val valid get() = titleError == null && priceError == null
}

class EditListingViewModel(
    private val listingId: Long,
    private val me: User,
    private val listings: ListingRepository,
    private val media: MediaStorage,
) : ViewModel() {
    private val _form = MutableStateFlow(ListingForm())
    val form = _form.asStateFlow()

    init {
        if (listingId != 0L) viewModelScope.launch {
            listings.get(listingId)?.let { l ->
                _form.value = ListingForm(
                    id = l.id, title = l.title, category = l.category, description = l.description,
                    priceMode = when (l.price) { is Price.PerDay -> PriceMode.PER_DAY; Price.Negotiable -> PriceMode.NEGOTIABLE; Price.Free -> PriceMode.FREE },
                    price = (l.price as? Price.PerDay)?.rubles?.toString().orEmpty(),
                    photos = l.photos, status = l.status, createdAt = l.createdAt,
                )
            }
        }
    }

    fun edit(block: ListingForm.() -> ListingForm) = _form.update(block)

    fun addPicked(uris: List<Uri>) = viewModelScope.launch {
        val copied = uris.mapNotNull { media.importCopy(it) }
        _form.update { it.copy(photos = (it.photos + copied).take(MAX_PHOTOS)) }
    }

    fun newCapture() = media.newCapture("jpg")

    fun addCaptured(uri: String) = _form.update { it.copy(photos = (it.photos + uri).take(MAX_PHOTOS)) }

    fun removePhoto(index: Int) = _form.update { it.copy(photos = it.photos.filterIndexed { i, _ -> i != index }) }

    suspend fun save(): Boolean {
        val f = _form.value
        if (!f.valid) {
            _form.update { it.copy(showErrors = true) }
            return false
        }
        listings.save(
            ToolListing(
                id = f.id, ownerId = me.id, title = f.title.trim(), category = f.category, description = f.description.trim(),
                price = when (f.priceMode) { PriceMode.PER_DAY -> Price.PerDay(f.price.toInt()); PriceMode.NEGOTIABLE -> Price.Negotiable; PriceMode.FREE -> Price.Free },
                photos = f.photos, status = f.status, createdAt = f.createdAt,
            ),
        )
        return true
    }

    companion object {
        const val MAX_PHOTOS = 5
        fun factory(id: Long, me: User) = viewModelFactory { initializer { EditListingViewModel(id, me, container.listings, container.media) } }
    }
}

@Composable
fun EditListingScreen(listingId: Long, me: User, onDone: () -> Unit) {
    val vm: EditListingViewModel = viewModel(key = "edit-$listingId", factory = EditListingViewModel.factory(listingId, me))
    val f by vm.form.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val left = EditListingViewModel.MAX_PHOTOS - f.photos.size

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(EditListingViewModel.MAX_PHOTOS)) { vm.addPicked(it) }
    var pending by remember { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        pending?.let { if (ok) vm.addCaptured(it) }
        pending = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (listingId == 0L) "Новое объявление" else "Редактирование") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.Outlined.Close, "Закрыть") } },
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    scope.launch {
                        if (vm.save()) {
                            onDone()
                            snackbar.showSnackbar(if (listingId == 0L) "Объявление опубликовано" else "Изменения сохранены")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
                    .height(52.dp),
            ) { Text(if (listingId == 0L) "Опубликовать" else "Сохранить") }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Фото · ${f.photos.size} из ${EditListingViewModel.MAX_PHOTOS}", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(f.photos) { i, uri ->
                    Box(Modifier.size(108.dp).clip(MaterialTheme.shapes.medium)) {
                        AsyncImage(MediaStorage.model(uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (i == 0) Text(
                            "обложка",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.align(Alignment.BottomStart).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                        IconButton(
                            onClick = { vm.removePhoto(i) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                        ) { Icon(Icons.Outlined.Close, "Убрать фото", tint = Color.White, modifier = Modifier.size(16.dp)) }
                    }
                }
                if (left > 0) {
                    item {
                        AddTile(Icons.Outlined.AddPhotoAlternate, "Галерея") {
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                    item {
                        AddTile(Icons.Outlined.PhotoCamera, "Камера") {
                            val (uri, stored) = vm.newCapture()
                            pending = stored
                            camera.launch(uri)
                        }
                    }
                }
            }
            OutlinedTextField(
                value = f.title,
                onValueChange = { v -> vm.edit { copy(title = v) } },
                label = { Text("Название") },
                placeholder = { Text("Например, перфоратор Bosch") },
                isError = f.showErrors && f.titleError != null,
                supportingText = { if (f.showErrors) f.titleError?.let { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Категория", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.forEach { c ->
                        FilterChip(selected = f.category == c, onClick = { vm.edit { copy(category = c) } }, label = { Text(c.title) })
                    }
                }
            }
            OutlinedTextField(
                value = f.description,
                onValueChange = { v -> vm.edit { copy(description = v) } },
                label = { Text("Описание") },
                placeholder = { Text("Что в комплекте, в каком состоянии, когда удобно передать") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Цена", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    PriceMode.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = f.priceMode == m,
                            onClick = { vm.edit { copy(priceMode = m) } },
                            shape = SegmentedButtonDefaults.itemShape(i, PriceMode.entries.size),
                        ) { Text(m.title) }
                    }
                }
                if (f.priceMode == PriceMode.PER_DAY) {
                    OutlinedTextField(
                        value = f.price,
                        onValueChange = { v -> vm.edit { copy(price = v.filter(Char::isDigit).take(5)) } },
                        label = { Text("Цена за день") },
                        suffix = { Text("₽/день") },
                        isError = f.showErrors && f.priceError != null,
                        supportingText = { if (f.showErrors) f.priceError?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

}

@Composable
private fun AddTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.size(108.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
