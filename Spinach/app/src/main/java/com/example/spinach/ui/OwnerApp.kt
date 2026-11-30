package com.example.spinach.ui

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.example.spinach.CampsiteCard
import com.example.spinach.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.Campsite
import com.example.spinach.QRCodeService
import com.example.spinach.ui.theme.SpinachTheme
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap

/** The pages of the owner side. An id and name belong to the campsite the page is about. */
private sealed interface OwnerScreen {
    /** The owner's campsites. */
    data object Home : OwnerScreen
    /** The owner's lotteries. */
    data object Lotteries : OwnerScreen
    /** The reservations of the owner's campsites. */
    data object Reservations : OwnerScreen
    /** Create a lottery. */
    data object CreateLottery : OwnerScreen
    /** Add a campsite to another owner's lottery. */
    data object SharedLotteries : OwnerScreen
    /** The notifications the owner sent. */
    data object SentNotifications : OwnerScreen
    /** The messages entrants sent to the owner. */
    data object Messages : OwnerScreen
    /** The links to the other pages. */
    data object More : OwnerScreen
    /** Register a new campsite. */
    data object RegisterCampsite : OwnerScreen
    /** Edit a campsite. */
    data class EditCampsite(val id: String, val name: String) : OwnerScreen
    /** A campsite's details and the links to its pages. */
    data class CampsiteMenu(val id: String, val name: String) : OwnerScreen
    /** A campsite's booked dates. */
    data class BookedDates(val id: String, val name: String) : OwnerScreen
    /** The waitlists of a campsite's lotteries. */
    data class Waitlist(val id: String, val name: String) : OwnerScreen
    /** Send a notification to a campsite's waitlists. */
    data class Notify(val id: String, val name: String) : OwnerScreen
    /** A campsite's rules. */
    data class Rules(val id: String, val name: String) : OwnerScreen
}

/**
 * The tabs at the bottom of the owner side.
 *
 * US 02.04.06: The Lotteries tab replaced the My lotteries button.
 *
 * Lottery navigation added with the help of ChatGPT, OpenAI,
 * "CMPUT 301 Update Lottery Listing", November 24, 2026.
 */
private val ownerTabs = listOf<AppTab<OwnerScreen>>(
    AppTab(OwnerScreen.Home, "Campsites", AppIcon.Drawable(R.drawable.ic_tent)),
    AppTab(OwnerScreen.Lotteries, "Lotteries", AppIcon.Drawable(R.drawable.ic_ticket)),
    AppTab(OwnerScreen.Reservations, "Bookings", AppIcon.Vector(Icons.Filled.DateRange)),
    AppTab(OwnerScreen.More, "More", AppIcon.Vector(Icons.Filled.Menu)),
)

/** The page Back goes to, or null for a tab's own page. */
private fun parentOf(screen: OwnerScreen): OwnerScreen? = when (screen) {
    is OwnerScreen.BookedDates -> OwnerScreen.CampsiteMenu(screen.id, screen.name)
    is OwnerScreen.Waitlist -> OwnerScreen.CampsiteMenu(screen.id, screen.name)
    is OwnerScreen.Notify -> OwnerScreen.CampsiteMenu(screen.id, screen.name)
    is OwnerScreen.Rules -> OwnerScreen.CampsiteMenu(screen.id, screen.name)
    is OwnerScreen.EditCampsite -> OwnerScreen.CampsiteMenu(screen.id, screen.name)
    is OwnerScreen.CampsiteMenu, OwnerScreen.RegisterCampsite -> OwnerScreen.Home
    OwnerScreen.CreateLottery, OwnerScreen.SharedLotteries -> OwnerScreen.Lotteries
    OwnerScreen.SentNotifications, OwnerScreen.Messages -> OwnerScreen.More
    OwnerScreen.Home, OwnerScreen.Lotteries, OwnerScreen.Reservations, OwnerScreen.More -> null
}

/** The tab a page belongs to. */
private fun tabOf(screen: OwnerScreen): OwnerScreen = parentOf(screen)?.let { tabOf(it) } ?: screen

// The owner side of the app. campsites are the owner's own campsites.

/**
 * Main screen for campsite owners.
 * Handles navigation between reservations, campsite settings,
 * lottery creation, and editing existing lotteries.
 *
 * US 02.04.06: Added navigation for viewing and editing lotteries.
 *
 * Lottery editing navigation added with the help of ChatGPT, OpenAI,
 * "CMPUT 301 Update Lottery Listing", November 24, 2026.
 */
@Composable
fun OwnerApp(ownerId: String, campsites: List<Campsite>, modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf<OwnerScreen>(OwnerScreen.Home) }
    // goes up when the open tab is tapped again, to go back to the start of that tab
    var restarts by remember { mutableIntStateOf(0) }
    val current = screen
    val parent = parentOf(current)

    BackHandler(enabled = current != OwnerScreen.Home) { screen = parent ?: OwnerScreen.Home }

    Column(modifier = modifier.fillMaxSize()) {
        if (parent != null) BackButton(onClick = { screen = parent })
        key(restarts) {
            when (current) {
                OwnerScreen.Home -> OwnerHomeScreen(
                    campsites = campsites,
                    onOpenCampsite = { screen = OwnerScreen.CampsiteMenu(it.id, it.name) },
                    onRegisterCampsite = { screen = OwnerScreen.RegisterCampsite },
                    modifier = Modifier.weight(1f),
                )
                OwnerScreen.More -> OwnerMore(
                    onMessages = { screen = OwnerScreen.Messages },
                    onSentNotifications = { screen = OwnerScreen.SentNotifications },
                    modifier = Modifier.weight(1f),
                )
                OwnerScreen.Reservations -> OwnerReservationsScreen(
                    ownerId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                OwnerScreen.SentNotifications -> SentNotificationsScreen(
                    senderId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                // US 01.14.01: messages entrants sent to this owner
                OwnerScreen.Messages -> OwnerMessagesScreen(
                    ownerId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                OwnerScreen.CreateLottery -> CreateLotteryScreen(
                    campsites = campsites,
                    userId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                OwnerScreen.SharedLotteries -> SharedLotteriesScreen(
                    campsites = campsites,
                    userId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                // The new campsite shows up in the list straight away through ownerCampsites' listener.
                OwnerScreen.RegisterCampsite -> CampsiteFormScreen(
                    existing = null,
                    onSaved = { screen = OwnerScreen.Home },
                    modifier = Modifier.weight(1f),
                )
                // US 02.04.06: Show lotteries the owner can edit
                OwnerScreen.Lotteries -> Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = { screen = OwnerScreen.CreateLottery }) { Text("Create a lottery") }
                        OutlinedButton(onClick = { screen = OwnerScreen.SharedLotteries }) {
                            Text("Join a shared lottery")
                        }
                    }
                    OwnerLotteriesScreen(
                        ownerId = ownerId,
                        campsites = campsites,
                        modifier = Modifier.weight(1f),
                    )
                }
                is OwnerScreen.EditCampsite -> {
                    // campsites only holds this owner's campsites, so another owner's id finds nothing.
                    val campsite = campsites.find { it.id == current.id }
                    if (campsite == null) {
                        NotYourCampsite(Modifier.weight(1f))
                    } else {
                        CampsiteFormScreen(
                            existing = campsite,
                            onSaved = { screen = OwnerScreen.CampsiteMenu(current.id, current.name) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is OwnerScreen.CampsiteMenu -> CampsiteMenu(
                    campsite = campsites.find { it.id == current.id },
                    onEdit = { screen = OwnerScreen.EditCampsite(current.id, current.name) },
                    onBookedDates = { screen = OwnerScreen.BookedDates(current.id, current.name) },
                    onWaitlist = { screen = OwnerScreen.Waitlist(current.id, current.name) },
                    onNotify = { screen = OwnerScreen.Notify(current.id, current.name) },
                    onRules = { screen = OwnerScreen.Rules(current.id, current.name) },
                    modifier = Modifier.weight(1f),
                )
                is OwnerScreen.BookedDates -> BookedDatesScreen(
                    campsiteId = current.id,
                    campsiteName = current.name,
                    modifier = Modifier.weight(1f),
                )
                is OwnerScreen.Waitlist -> WaitlistScreen(
                    campsiteId = current.id,
                    campsiteName = current.name,
                    modifier = Modifier.weight(1f),
                )
                is OwnerScreen.Rules -> CampsiteRulesScreen(
                    campsiteId = current.id,
                    campsiteName = current.name,
                    ownerId = ownerId,
                    modifier = Modifier.weight(1f),
                )
                is OwnerScreen.Notify -> SendNotificationScreen(
                    campsiteId = current.id,
                    campsiteName = current.name,
                    senderId = ownerId,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        AppTabs(
            tabs = ownerTabs,
            selected = tabOf(current),
            onSelect = { if (it == screen) restarts++ else screen = it },
        )
    }
}

/**
 * The owner's campsites. The other owner features are in the tabs.
 */
@Composable
private fun OwnerHomeScreen(
    campsites: List<Campsite>,
    onOpenCampsite: (Campsite) -> Unit,
    onRegisterCampsite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { PageTitle("My campsites", subtitle = "Manage your campsites and their QR codes") }
        item {
            Button(onClick = onRegisterCampsite, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Register a campsite", modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (campsites.isEmpty()) {
            item {
                EmptyState(
                    AppIcon.Drawable(R.drawable.ic_tent),
                    "No campsites yet. Register your first one to start taking bookings.",
                )
            }
        } else {
            items(campsites) { campsite -> CampsiteCard(campsite, onClick = { onOpenCampsite(campsite) }) }
        }
    }
}

/** The More tab, with the links to the owner's messages and sent notifications. */
@Composable
private fun OwnerMore(
    onMessages: () -> Unit,
    onSentNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageTitle("More")
        // US 01.14.01: messages from entrants
        MenuTile(
            icon = AppIcon.Vector(Icons.Filled.Email),
            title = "Messages from entrants",
            subtitle = "Questions about their reservations",
            onClick = onMessages,
        )
        MenuTile(
            icon = AppIcon.Vector(Icons.Filled.Notifications),
            title = "Sent notifications",
            subtitle = "Everything you sent to your waitlists",
            onClick = onSentNotifications,
        )
    }
}

/**
 * CampsiteMenu
 * The owner view of one of their campsites: every stored detail, a button to edit them,
 * and the buttons for booked dates, the lottery waitlist and notifications.
 *
 * To cover:
 * - US 02.01.04 As a campsite owner, I want to view details of my campsite.
 *
 * @param campsite The campsite to show, or null when it is not one of this owner's campsites.
 * @param onEdit Called when the owner taps Edit details.
 * @param onBookedDates Called when the owner taps Booked dates.
 * @param onWaitlist Called when the owner taps Lottery waitlist.
 * @param onNotify Called when the owner taps Notify the waitlist.
 * @param modifier Modifier for the screen's outer column.
 */
@Composable
private fun CampsiteMenu(
    campsite: Campsite?,
    onEdit: () -> Unit,
    onBookedDates: () -> Unit,
    onWaitlist: () -> Unit,
    onNotify: () -> Unit,
    onRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // campsites only holds this owner's campsites, so another owner's campsite is not found.
    if (campsite == null) {
        NotYourCampsite(modifier)
        return
    }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CampsitePhoto(
            campsite = campsite,
            description = "Photo of ${campsite.name}",
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(MaterialTheme.shapes.large),
        )
        PageTitle(campsite.name.ifEmpty { "Unnamed campsite" })
        SpinachCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ownerDetailLines(campsite).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text("Edit details")
        }
        MenuTile(AppIcon.Vector(Icons.Filled.DateRange), "Booked dates", onBookedDates)
        MenuTile(AppIcon.Drawable(R.drawable.ic_ticket), "Lottery waitlist", onWaitlist)
        MenuTile(AppIcon.Vector(Icons.Filled.Notifications), "Notify the waitlist", onNotify)
        MenuTile(AppIcon.Vector(Icons.Filled.Info), "Campsite rules", onRules)
        SpinachCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Promotional QR code", style = MaterialTheme.typography.titleMedium)
                CampsiteQrCode(campsite)
            }
        }
    }
}

/**
 * Shown instead of the owner view or the edit form when the campsite is not one of the
 * current owner's campsites (US 02.01.03, US 02.01.04).
 *
 * @param modifier Modifier for the message.
 */
@Composable
private fun NotYourCampsite(modifier: Modifier = Modifier) {
    Text(
        "You can only view and edit campsites you own.",
        modifier = modifier.padding(16.dp),
    )
}

/**
 * The detail lines of the owner view (US 02.01.04).
 *
 * @param campsite The campsite to describe.
 * @return Its location, description, maximum occupancy, map coordinates, tags, image and QR code.
 */
fun ownerDetailLines(campsite: Campsite): List<String> = buildList {
    add("Location: ${campsite.location}")
    add("Description: ${campsite.description}")
    add("Max occupancy: ${campsite.maxOccupancy}")
    add("Map: ${campsite.mapCoordinates.latitude}, ${campsite.mapCoordinates.longitude}")
    add("Tags: " + campsite.tags.joinToString(", ").ifEmpty { "None" })
    add("Image: " + campsite.images.joinToString(", ").ifEmpty { "None" })
    add("QR code: " + campsite.qrCode.ifEmpty { "Not generated yet" })
}

/** Android Studio preview: owner app, with sample data. */
@Preview(showBackground = true)
@Composable
private fun OwnerAppPreview() {
    SpinachTheme {
        OwnerApp(
            ownerId = "preview",
            campsites = listOf(
                Campsite(id = "c1", name = "Lakeside Site 4", location = "Jasper, AB", maxOccupancy = 6),
                Campsite(id = "c2", name = "Pine Ridge"),
            ),
        )
    }
}

/**
 * CampsiteQrCode
 * Shows a campsite's promotional QR code on the owner's campsite page.
 *
 * Campsites registered before QR codes were added have a blank [Campsite.qrCode], so the
 * code is built from the campsite's ID instead. The result is the same text either way.
 * The image is only regenerated when the QR text changes.
 *
 * To cover:
 * - US 02.02.01 As a campsite owner, I want the system to generate a unique QR code that
 *   links to the campsite details.
 *
 * @param campsite The campsite whose QR code to show.
 */
@Composable
private fun CampsiteQrCode(campsite: Campsite) {
    val payload = campsite.qrCode.ifBlank { QRCodeService.payloadFor(campsite.id) }
    val bitmap = remember(payload) { QRCodeService.toBitmap(QRCodeService.encode(payload)).asImageBitmap() }
    Image(
        bitmap = bitmap,
        contentDescription = "QR code for ${campsite.name}",
        modifier = Modifier.size(200.dp),
    )
}
