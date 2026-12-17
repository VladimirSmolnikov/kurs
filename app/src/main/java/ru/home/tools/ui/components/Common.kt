package ru.home.tools.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Stairs
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import ru.home.tools.data.MediaStorage
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.Building
import ru.home.tools.model.Category
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.ToolListing
import ru.home.tools.model.User
import ru.home.tools.ui.theme.StatusColors
import ru.home.tools.ui.theme.color

@Composable
fun BuildingBadge(building: Building, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(if (large) 8.dp else 6.dp))
            .background(building.color())
            .padding(horizontal = if (large) 8.dp else 6.dp, vertical = if (large) 3.dp else 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (large) building.title else building.short,
            color = Color.White,
            style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = content, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AvailabilityPill(busy: Boolean, modifier: Modifier = Modifier) =
    if (busy) Pill("Занят", StatusColors.busyContainer, StatusColors.busy, modifier)
    else Pill("Доступен", StatusColors.freeContainer, StatusColors.free, modifier)

@Composable
fun BookingStatusPill(status: BookingStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        BookingStatus.ACTIVE -> StatusColors.freeContainer to StatusColors.free
        BookingStatus.REQUESTED -> StatusColors.warningContainer to StatusColors.warning
        BookingStatus.CONFIRMED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BookingStatus.DECLINED, BookingStatus.CANCELLED -> StatusColors.dangerContainer to StatusColors.danger
        else -> StatusColors.busyContainer to StatusColors.busy
    }
    Pill(status.title, bg, fg, modifier)
}

@Composable
fun ListingStatusPill(status: ListingStatus, modifier: Modifier = Modifier) = when (status) {
    ListingStatus.PUBLISHED -> Pill("Опубликовано", StatusColors.freeContainer, StatusColors.free, modifier)
    ListingStatus.PAUSED -> Pill("Снято с публикации", StatusColors.busyContainer, StatusColors.busy, modifier)
    ListingStatus.BLOCKED -> Pill("Скрыто модерацией", StatusColors.dangerContainer, StatusColors.danger, modifier)
}

fun Category.icon(): ImageVector = when (this) {
    Category.POWER -> Icons.Outlined.Build
    Category.HAND -> Icons.Outlined.Handyman
    Category.LADDERS -> Icons.Outlined.Stairs
    Category.CLEANING -> Icons.Outlined.CleaningServices
    Category.MEASURE -> Icons.Outlined.Straighten
    Category.PAINT -> Icons.Outlined.FormatPaint
    Category.GARDEN -> Icons.Outlined.Park
}

/** First photo of the listing, or the category icon when the owner did not add any. */
@Composable
fun ListingPhoto(listing: ToolListing, modifier: Modifier = Modifier, index: Int = 0) {
    val uri = listing.photos.getOrNull(index)
    if (uri != null) {
        AsyncImage(
            model = MediaStorage.model(uri),
            contentDescription = listing.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        )
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(listing.category.icon(), null, tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
        }
    }
}

@Composable
fun UserAvatar(user: User, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    if (user.photoUri != null) {
        AsyncImage(
            model = MediaStorage.model(user.photoUri),
            contentDescription = user.name,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape),
        )
    } else {
        Box(
            modifier
                .size(size)
                .clip(CircleShape)
                .background(user.building.color().copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(user.initials, color = user.building.color(), style = MaterialTheme.typography.titleMedium, fontSize = (size.value * 0.36f).sp)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, hint: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(72.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        trailing()
    }
}

@Composable
fun CenteredLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}
