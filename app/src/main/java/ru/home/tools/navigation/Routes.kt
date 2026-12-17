package ru.home.tools.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable data object CatalogRoute
@Serializable data object BookingsRoute
@Serializable data object ChatsRoute
@Serializable data object ProfileRoute

@Serializable data class ListingRoute(val listingId: Long)
@Serializable data class EditListingRoute(val listingId: Long = 0)
@Serializable data class BookingRoute(val bookingId: Long)
@Serializable data class ChatRoute(val chatId: Long)
@Serializable data object MyListingsRoute
@Serializable data object RulesRoute
@Serializable data object EditProfileRoute
@Serializable data object AdminRoute

enum class TopLevel(val route: Any, val label: String, val selected: ImageVector, val unselected: ImageVector) {
    CATALOG(CatalogRoute, "Каталог", Icons.Filled.GridView, Icons.Outlined.GridView),
    BOOKINGS(BookingsRoute, "Мои аренды", Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable),
    CHATS(ChatsRoute, "Чаты", Icons.Filled.Forum, Icons.Outlined.Forum),
    PROFILE(ProfileRoute, "Профиль", Icons.Filled.Person, Icons.Outlined.Person),
}
