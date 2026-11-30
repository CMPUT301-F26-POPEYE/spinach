package com.example.spinach.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import com.example.spinach.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.spinach.Lottery
import com.example.spinach.SearchScreen

/** The pages of the entrant side. */
private sealed interface EntrantScreen {
    /** Search, browse and filter the campsites. This is the Explore tab. */
    data object Search : EntrantScreen
    /** The entrant's lotteries. */
    data object Lotteries : EntrantScreen
    /** The entrant's reservations. */
    data object Reservations : EntrantScreen
    /** The notifications the entrant received. */
    data object Notifications : EntrantScreen
    /**
     * Reserve a campsite after winning.
     *
     * @property lottery The lottery the entrant won.
     */
    data class Reserve(val lottery: Lottery) : EntrantScreen
    /** The links to the other pages. */
    data object More : EntrantScreen
    /** Scan a campsite's QR code. */
    data object ScanQr : EntrantScreen
    /** The app's policy and guidelines. */
    data object Policy : EntrantScreen
}

/** The tabs at the bottom of the entrant side. */
private val entrantTabs = listOf<AppTab<EntrantScreen>>(
    AppTab(EntrantScreen.Search, "Explore", AppIcon.Vector(Icons.Filled.Search)),
    AppTab(EntrantScreen.Lotteries, "Lotteries", AppIcon.Drawable(R.drawable.ic_ticket)),
    AppTab(EntrantScreen.Reservations, "Bookings", AppIcon.Vector(Icons.Filled.DateRange)),
    AppTab(EntrantScreen.Notifications, "Alerts", AppIcon.Vector(Icons.Filled.Notifications)),
    AppTab(EntrantScreen.More, "More", AppIcon.Vector(Icons.Filled.Menu)),
)

/** The page Back goes to, or null for a tab's own page. */
private fun parentOf(screen: EntrantScreen): EntrantScreen? = when (screen) {
    is EntrantScreen.Reserve -> EntrantScreen.Lotteries
    EntrantScreen.ScanQr -> EntrantScreen.Search
    EntrantScreen.Policy -> EntrantScreen.More
    else -> null
}

/** The entrant side of the app. entrantId must be the same id the rest of the app uses for this person. */
@Composable
fun EntrantApp(entrantId: String, modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf<EntrantScreen>(EntrantScreen.Search) }
    // goes up when the open tab is tapped again, to go back to the start of that tab
    var restarts by remember { mutableIntStateOf(0) }
    val current = screen
    val parent = parentOf(current)

    BackHandler(enabled = current != EntrantScreen.Search) { screen = parent ?: EntrantScreen.Search }

    Column(modifier = modifier.fillMaxSize()) {
        if (parent != null) BackButton(onClick = { screen = parent })
        key(restarts) {
            when (current) {
                // US 01.01.01 to 01.01.06, 01.02.01 (Arnav)
                EntrantScreen.Search -> SearchScreen(
                    modifier = Modifier.weight(1f),
                    onScanQr = { screen = EntrantScreen.ScanQr },
                )
                // US 01.02.02, 01.03.01, 01.03.02 (Karim)
                EntrantScreen.Lotteries -> EntrantLotteriesScreen(
                    entrantId = entrantId,
                    onReserve = { screen = EntrantScreen.Reserve(it) },
                    modifier = Modifier.weight(1f),
                )
                // US 01.06.01, 01.07.01 (Karim)
                EntrantScreen.Reservations -> EntrantReservationsScreen(
                    entrantId = entrantId,
                    modifier = Modifier.weight(1f),
                )
                // Notifications the entrant received, with sender names (Anas)
                EntrantScreen.Notifications -> EntrantNotificationsScreen(
                    entrantId = entrantId,
                    modifier = Modifier.weight(1f),
                )
                // US 01.04.01, 01.04.02, 01.05.01 (Karim)
                is EntrantScreen.Reserve -> ConfirmReservationScreen(
                    entrantId = entrantId,
                    lottery = current.lottery,
                    modifier = Modifier.weight(1f),
                )
                EntrantScreen.More -> EntrantMore(onOpen = { screen = it }, modifier = Modifier.weight(1f))
                // US 01.12.01 (Ali)
                EntrantScreen.ScanQr -> ScanQrScreen(modifier = Modifier.weight(1f))
                EntrantScreen.Policy -> PolicyScreen(modifier = Modifier.weight(1f))
            }
        }
        AppTabs(
            tabs = entrantTabs,
            selected = parent ?: current,
            onSelect = { if (it == screen) restarts++ else screen = it },
        )
    }
}

/** The More tab. The profile and accessibility settings are in the account menu in MainActivity. */
@Composable
private fun EntrantMore(onOpen: (EntrantScreen) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageTitle("More")
        MenuTile(
            icon = AppIcon.Drawable(R.drawable.ic_qr),
            title = "Scan a QR code",
            subtitle = "Open a campsite from its code",
            onClick = { onOpen(EntrantScreen.ScanQr) },
        )
        MenuTile(
            icon = AppIcon.Vector(Icons.Filled.Info),
            title = "App policy and guidelines",
            subtitle = "How lotteries and reservations work",
            onClick = { onOpen(EntrantScreen.Policy) },
        )
    }
}

/** US 01.11.01: the app's policy and guidelines. */
@Composable
private fun PolicyScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PageTitle("App policy and guidelines")
        listOf(
            "You are identified by this device. No username or password is needed.",
            "Joining a lottery puts you on its waiting list. Winners are drawn at random after registration closes, and everyone is notified of the result.",
            "If you win, choose your campsite and dates before the booking period ends, or decline so the spot can go to someone else.",
            "Read and follow each campsite's rules. Owners can reject reservations that break them.",
            "You can turn notifications off and delete your profile at any time from Profile in the account menu.",
            "Admins can remove campsites, profiles and images that break these guidelines.",
        ).forEach { rule ->
            SpinachCard(modifier = Modifier.fillMaxWidth()) {
                IconLine(AppIcon.Vector(Icons.Filled.Check), rule, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
