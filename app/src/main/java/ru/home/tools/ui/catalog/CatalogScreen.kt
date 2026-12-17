package ru.home.tools.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import ru.home.tools.container
import ru.home.tools.data.ListingRepository
import ru.home.tools.model.Building
import ru.home.tools.model.Category
import ru.home.tools.model.ListingCard
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.User
import ru.home.tools.ui.components.AvailabilityPill
import ru.home.tools.ui.components.BuildingBadge
import ru.home.tools.ui.components.EmptyState
import ru.home.tools.ui.components.ListingPhoto
import ru.home.tools.ui.theme.color

data class CatalogFilters(
    val query: String = "",
    val building: Building? = null,
    val category: Category? = null,
)

data class CatalogUiState(
    val filters: CatalogFilters = CatalogFilters(),
    val cards: List<ListingCard> = emptyList(),
    val loading: Boolean = true,
)

class CatalogViewModel(listings: ListingRepository, private val me: User) : ViewModel() {
    private val filters = MutableStateFlow(CatalogFilters())

    @OptIn(FlowPreview::class)
    private val debouncedQuery = filters.debounce(300)

    val state: StateFlow<CatalogUiState> = combine(filters, debouncedQuery, listings.cards()) { f, debounced, cards ->
        val q = debounced.query.trim().lowercase()
        val visible = cards
            .filter { it.listing.status == ListingStatus.PUBLISHED }
            .filter { f.building == null || it.owner.building == f.building }
            .filter { f.category == null || it.listing.category == f.category }
            .filter { q.isEmpty() || q in it.listing.title.lowercase() || q in it.listing.description.lowercase() }
            // neighbours' free tools first, the closest on top; my own listings go last
            .sortedWith(
                compareBy<ListingCard> { it.owner.id == me.id }
                    .thenBy { it.busyToday }
                    .thenBy { me.building.minutesTo(it.owner.building) }
                    .thenByDescending { it.listing.createdAt },
            )
        CatalogUiState(f, visible, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogUiState())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }
    fun setBuilding(b: Building?) = filters.update { it.copy(building = b) }
    fun setCategory(c: Category?) = filters.update { it.copy(category = if (it.category == c) null else c) }

    companion object {
        fun factory(me: User) = viewModelFactory { initializer { CatalogViewModel(container.listings, me) } }
    }
}

@Composable
fun CatalogScreen(me: User, onOpen: (Long) -> Unit, onAdd: () -> Unit) {
    val vm: CatalogViewModel = viewModel(factory = CatalogViewModel.factory(me))
    val s by vm.state.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(2) }) { Header(me, s, vm) }
        if (!s.loading && s.cards.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyState(
                    Icons.Outlined.SearchOff,
                    "Ничего не нашлось",
                    if (s.filters == CatalogFilters()) "Пока никто не выставил инструмент — станьте первым!" else "Попробуйте другой корпус или категорию — или выставьте свой инструмент.",
                    action = "Выставить инструмент",
                    onAction = onAdd,
                )
            }
        }
        items(s.cards, key = { it.listing.id }) { card -> ListingTile(card, me, onClick = { onOpen(card.listing.id) }) }
    }
}

@Composable
private fun Header(me: User, s: CatalogUiState, vm: CatalogViewModel) {
    Column(Modifier.statusBarsPadding().padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Привет, ${me.name.substringBefore(' ')}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            BuildingBadge(me.building)
        }
        Text("Инструменты дома", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp))
        OutlinedTextField(
            value = s.filters.query,
            onValueChange = vm::setQuery,
            placeholder = { Text("Дрель, стремянка, пылесос…") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (s.filters.query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Outlined.Close, "Очистить") }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(selected = s.filters.building == null, onClick = { vm.setBuilding(null) }, label = { Text("Все корпуса") })
            }
            items(Building.entries) { b ->
                FilterChip(
                    selected = s.filters.building == b,
                    onClick = { vm.setBuilding(if (s.filters.building == b) null else b) },
                    label = { Text(b.title) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(b.color())) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = b.color().copy(alpha = 0.18f)),
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            items(Category.entries) { c ->
                FilterChip(selected = s.filters.category == c, onClick = { vm.setCategory(c) }, label = { Text(c.title) })
            }
        }
        Text(
            if (s.loading) " " else "${s.cards.size} ${toolsWord(s.cards.size)} рядом",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun ListingTile(card: ListingCard, me: User, onClick: () -> Unit) {
    val l = card.listing
    val mine = card.owner.id == me.id
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Box {
            ListingPhoto(l, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
            AvailabilityPill(card.busyToday, Modifier.align(Alignment.TopStart).padding(8.dp))
            BuildingBadge(card.owner.building, Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
            Text(l.price.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.AutoMirrored.Outlined.DirectionsWalk, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text(
                    if (mine) " ваше объявление" else " ${card.owner.building.title} · ${me.building.minutesTo(card.owner.building)} мин",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun toolsWord(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "инструмент"
        m10 in 2..4 && m100 !in 12..14 -> "инструмента"
        else -> "инструментов"
    }
}
