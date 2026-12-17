package ru.home.tools.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.home.tools.AppContainer
import ru.home.tools.container
import ru.home.tools.model.User
import ru.home.tools.ui.admin.AdminScreen
import ru.home.tools.ui.auth.AuthScreen
import ru.home.tools.ui.bookings.BookingScreen
import ru.home.tools.ui.bookings.BookingsScreen
import ru.home.tools.ui.catalog.CatalogScreen
import ru.home.tools.ui.chat.ChatScreen
import ru.home.tools.ui.chat.ChatsScreen
import ru.home.tools.ui.components.CenteredLoading
import ru.home.tools.ui.listing.EditListingScreen
import ru.home.tools.ui.listing.ListingScreen
import ru.home.tools.ui.profile.EditProfileScreen
import ru.home.tools.ui.profile.MyListingsScreen
import ru.home.tools.ui.profile.ProfileScreen
import ru.home.tools.ui.profile.RulesScreen

val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

sealed interface AppGate {
    data object Loading : AppGate
    data object SignedOut : AppGate
    data class SignedIn(val user: User, val unread: Int) : AppGate
}

class RootViewModel(container: AppContainer) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val gate: StateFlow<AppGate> = combine(container.ready, container.users.currentUser) { ready, user -> ready to user }
        .flatMapLatest { (ready, user) ->
            when {
                !ready -> flowOf(AppGate.Loading)
                user == null -> flowOf(AppGate.SignedOut)
                else -> container.chats.unreadTotal(user.id).map { AppGate.SignedIn(user, it) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppGate.Loading)

    companion object {
        val Factory = viewModelFactory { initializer { RootViewModel(container) } }
    }
}

@Composable
fun HomeToolsApp(vm: RootViewModel = viewModel(factory = RootViewModel.Factory)) {
    val gate by vm.gate.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalSnackbar provides snackbar) {
        when (val g = gate) {
            AppGate.Loading -> CenteredLoading()
            AppGate.SignedOut -> AuthScreen()
            // keyed by user so switching accounts resets the whole back stack
            is AppGate.SignedIn -> androidx.compose.runtime.key(g.user.id) { MainScaffold(g.user, g.unread, snackbar) }
        }
    }
}

@Composable
private fun MainScaffold(me: User, unread: Int, snackbar: SnackbarHostState) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = TopLevel.entries.firstOrNull { tab -> entry?.destination?.hasRoute(tab.route::class) == true }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (current != null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 0.dp) {
                    TopLevel.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == current,
                            onClick = { nav.openTab(tab) },
                            icon = {
                                BadgedBox(badge = { if (tab == TopLevel.CHATS && unread > 0) Badge { Text("$unread") } }) {
                                    Icon(if (tab == current) tab.selected else tab.unselected, null)
                                }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(current == TopLevel.CATALOG || current == TopLevel.BOOKINGS, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                FloatingActionButton(
                    onClick = { nav.navigate(EditListingRoute()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Icon(Icons.Filled.Add, contentDescription = "Выставить инструмент") }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(nav, startDestination = CatalogRoute) {
                composable<CatalogRoute> { CatalogScreen(me, onOpen = { nav.navigate(ListingRoute(it)) }, onAdd = { nav.navigate(EditListingRoute()) }) }
                composable<BookingsRoute> { BookingsScreen(me, onOpen = { nav.navigate(BookingRoute(it)) }, onChat = { nav.navigate(ChatRoute(it)) }) }
                composable<ChatsRoute> { ChatsScreen(me, onOpen = { nav.navigate(ChatRoute(it)) }) }
                composable<ProfileRoute> {
                    ProfileScreen(
                        me = me,
                        onMyListings = { nav.navigate(MyListingsRoute) },
                        onBookings = { nav.openTab(TopLevel.BOOKINGS) },
                        onRules = { nav.navigate(RulesRoute) },
                        onEdit = { nav.navigate(EditProfileRoute) },
                        onAdmin = { nav.navigate(AdminRoute) },
                    )
                }
                composable<ListingRoute> { e ->
                    ListingScreen(
                        listingId = e.toRoute<ListingRoute>().listingId,
                        me = me,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(EditListingRoute(it)) },
                        onChat = { nav.navigate(ChatRoute(it)) },
                        onBooked = { nav.navigate(BookingRoute(it)) },
                    )
                }
                composable<EditListingRoute> { e ->
                    EditListingScreen(listingId = e.toRoute<EditListingRoute>().listingId, me = me, onDone = { nav.popBackStack() })
                }
                composable<BookingRoute> { e ->
                    BookingScreen(
                        bookingId = e.toRoute<BookingRoute>().bookingId,
                        me = me,
                        onBack = { nav.popBackStack() },
                        onChat = { nav.navigate(ChatRoute(it)) },
                        onListing = { nav.navigate(ListingRoute(it)) },
                    )
                }
                composable<ChatRoute> { e ->
                    ChatScreen(
                        chatId = e.toRoute<ChatRoute>().chatId,
                        me = me,
                        onBack = { nav.popBackStack() },
                        onBooking = { nav.navigate(BookingRoute(it)) },
                        onListing = { nav.navigate(ListingRoute(it)) },
                    )
                }
                composable<MyListingsRoute> {
                    MyListingsScreen(me, onBack = { nav.popBackStack() }, onOpen = { nav.navigate(ListingRoute(it)) }, onEdit = { nav.navigate(EditListingRoute(it)) })
                }
                composable<RulesRoute> { RulesScreen(onBack = { nav.popBackStack() }) }
                composable<EditProfileRoute> { EditProfileScreen(me, onBack = { nav.popBackStack() }) }
                composable<AdminRoute> { AdminScreen(me, onBack = { nav.popBackStack() }, onOpenListing = { nav.navigate(ListingRoute(it)) }) }
            }
        }
    }
}

private fun NavHostController.openTab(tab: TopLevel) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
