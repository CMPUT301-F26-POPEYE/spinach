package com.example.spinach.ui

import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import com.example.spinach.CampsitePhotos
import com.example.spinach.R
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.spinach.AdminRepository
import com.example.spinach.AdminRules
import com.example.spinach.Campsite
import com.example.spinach.ImageRef
import com.example.spinach.Message
import com.example.spinach.MessageRepository
import com.example.spinach.MessageRules
import com.example.spinach.Notification
import com.example.spinach.NotificationRepository
import com.example.spinach.NotificationRules
import com.example.spinach.ProfileSummary
import com.example.spinach.Review
import com.example.spinach.UserNames
import com.google.firebase.firestore.ListenerRegistration



/**
 * Lists the screens available to the administrator.
 *
 * US 03.09.01 and US 03.10.01:
 * Includes the campsite rating and review moderation screen.
 *
 * Updated with the help of ChatGPT, OpenAI,
 * "CMPUT 301 Admin Ratings and Reviews",
 * November 28, 2026.
 */
private enum class AdminScreen(val label: String) {
    Campsites("Campsites"),
    Profiles("Profiles"),
    Images("Images"),
    RatingsReviews("Reviews"), // Admin moderation
    Logs("Logs"),
}

/**
 * The admin side of the app. Show it only to a user for whom AdminRepository.isAdmin is true.
 * US 03.01.01 to 03.08.01, 03.12.01. US 03.11.01 is the switch in MainActivity back to the owner screens.
 */
@Composable
fun AdminApp(modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf(AdminScreen.Campsites) }

    BackHandler(enabled = screen != AdminScreen.Campsites) { screen = AdminScreen.Campsites }

    Column(modifier = modifier.fillMaxSize()) {
        when (screen) {
            AdminScreen.Campsites -> AdminCampsitesScreen(modifier = Modifier.weight(1f))
            AdminScreen.Profiles -> AdminProfilesScreen(modifier = Modifier.weight(1f))
            AdminScreen.Images -> AdminImagesScreen(modifier = Modifier.weight(1f))
            // US 03.09.01 and US 03.10.01
            // US 03.09.01 and US 03.10.01: Admin moderation
            AdminScreen.RatingsReviews -> AdminRatingsReviewsScreen(
                modifier = Modifier.weight(1f)
            )
            AdminScreen.Logs -> AdminLogsScreen(modifier = Modifier.weight(1f))
        }
        AppTabs(
            tabs = AdminScreen.entries.map { AppTab(it, it.label, it.icon()) },
            selected = screen,
            onSelect = { screen = it },
        )
    }
}

/** The icon on this screen's tab. */
private fun AdminScreen.icon(): AppIcon = when (this) {
    AdminScreen.Campsites -> AppIcon.Drawable(R.drawable.ic_tent)
    AdminScreen.Profiles -> AppIcon.Vector(Icons.Filled.Person)
    AdminScreen.Images -> AppIcon.Drawable(R.drawable.ic_image)
    AdminScreen.RatingsReviews -> AppIcon.Vector(Icons.Filled.Star)
    AdminScreen.Logs -> AppIcon.Vector(Icons.AutoMirrored.Filled.List)
}

/** US 03.08.01 and US 03.12.01: switches between the notification log and the message log. */
@Composable
private fun AdminLogsScreen(modifier: Modifier = Modifier) {
    var showMessages by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        FlowRow(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !showMessages,
                onClick = { showMessages = false },
                label = { Text("Notifications") },
            )
            FilterChip(
                selected = showMessages,
                onClick = { showMessages = true },
                label = { Text("Messages") },
            )
        }
        if (showMessages) {
            AdminMessagesScreen(modifier = Modifier.weight(1f))
        } else {
            AdminNotificationsScreen(modifier = Modifier.weight(1f))
        }
    }
}

/** Asks the admin to confirm before something is removed. */
@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The search field above the admin lists. */
@Composable
private fun SearchBox(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        label = { Text("Search") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** A line of text on an admin screen. Errors use the theme's error colour. */
@Composable
private fun ScreenMessage(text: String, isError: Boolean = false) {
    Text(
        text = text,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/** What the admin chose to do with a campsite, while waiting for them to confirm it. */
private enum class CampsiteAction { REMOVE_CAMPSITE, REMOVE_OWNER }

/**
 * The admin's list of campsites.
 * US 03.04.01 browse, US 03.01.01 remove a campsite, US 03.07.01 remove an owner.
 */
@Composable
private fun AdminCampsitesScreen(modifier: Modifier = Modifier) {
    var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Pair<Campsite, CampsiteAction>?>(null) }

    DisposableEffect(Unit) {
        val registration = AdminRepository().listenCampsites(
            onResult = {
                campsites = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    // Show owners by name, not ID. The search box matches either.
    val ownerNames = rememberUserNames(campsites.map { it.ownerId })
    val shown = campsites.filter {
        AdminRules.matches(query, it.name, it.location, it.ownerId, ownerNames[it.ownerId].orEmpty())
    }

    Column(modifier = modifier) {
        PageTitle("Campsites", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
        SearchBox(query) { query = it }
        error?.let { ScreenMessage("Could not load campsites: $it", isError = true) }
        if (status.isNotEmpty()) ScreenMessage(status)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (shown.isEmpty()) item { EmptyState(AppIcon.Drawable(R.drawable.ic_tent), "No campsites.") }
            items(shown) { campsite ->
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(campsite.name.ifEmpty { "Unnamed campsite" }, style = MaterialTheme.typography.titleSmall)
                        Text(campsite.location, style = MaterialTheme.typography.bodyMedium)
                        Text("Owner ${UserNames.label(campsite.ownerId, ownerNames)}", style = MaterialTheme.typography.bodySmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(onClick = { pending = campsite to CampsiteAction.REMOVE_CAMPSITE }) {
                                Text("Remove campsite")
                            }
                            OutlinedButton(onClick = { pending = campsite to CampsiteAction.REMOVE_OWNER }) {
                                Text("Remove owner")
                            }
                        }
                    }
                }
            }
        }
    }

    val current = pending
    if (current != null) {
        val (campsite, action) = current
        val removeOwner = action == CampsiteAction.REMOVE_OWNER
        ConfirmDialog(
            title = if (removeOwner) "Remove this owner?" else "Remove this campsite?",
            text = if (removeOwner) {
                "This deletes the owner's profile and every campsite and lottery they own."
            } else {
                "This deletes ${campsite.name.ifEmpty { "this campsite" }}."
            },
            confirmLabel = "Remove",
            onConfirm = {
                pending = null
                val finished: (Result<Unit>) -> Unit = { result ->
                    status = result.fold({ "Removed" }, { it.message ?: "Could not remove" })
                }
                if (removeOwner) AdminRepository().removeOwner(campsite.ownerId, finished)
                else AdminRepository().deleteCampsite(campsite.id, finished)
            },
            onDismiss = { pending = null },
        )
    }
}

/** The admin's list of profiles. US 03.05.01 browse, US 03.02.01 remove. */
@Composable
private fun AdminProfilesScreen(modifier: Modifier = Modifier) {
    var profiles by remember { mutableStateOf<List<ProfileSummary>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ProfileSummary?>(null) }

    DisposableEffect(Unit) {
        val registration = AdminRepository().listenProfiles(
            onResult = {
                profiles = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    val shown = profiles.filter { AdminRules.matches(query, it.name, it.email, it.phone, it.id) }

    Column(modifier = modifier) {
        PageTitle("Profiles", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
        SearchBox(query) { query = it }
        error?.let { ScreenMessage("Could not load profiles: $it", isError = true) }
        if (status.isNotEmpty()) ScreenMessage(status)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (shown.isEmpty()) item { EmptyState(AppIcon.Vector(Icons.Filled.Person), "No profiles.") }
            items(shown) { profile ->
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(profile.name.ifEmpty { "No name" }, style = MaterialTheme.typography.titleSmall)
                        if (profile.email.isNotEmpty()) Text(profile.email)
                        if (profile.phone.isNotEmpty()) Text(profile.phone)
                        Text(profile.id, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { pending = profile }) { Text("Remove profile") }
                    }
                }
            }
        }
    }

    val current = pending
    if (current != null) {
        ConfirmDialog(
            title = "Remove this profile?",
            text = current.name.ifEmpty { current.id },
            confirmLabel = "Remove",
            onConfirm = {
                pending = null
                AdminRepository().deleteProfile(current.id) { result ->
                    status = result.fold({ "Profile removed" }, { it.message ?: "Could not remove" })
                }
            },
            onDismiss = { pending = null },
        )
    }
}

/**
 * The admin's list of campsite images. US 03.06.01 browse, US 03.03.01 remove.
 * The address is shown too, for images that can't be loaded.
 */
@Composable
private fun AdminImagesScreen(modifier: Modifier = Modifier) {
    var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ImageRef?>(null) }

    DisposableEffect(Unit) {
        val registration = AdminRepository().listenCampsites(
            onResult = {
                campsites = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    val images = remember(campsites) { AdminRules.images(campsites) }

    Column(modifier = modifier) {
        PageTitle("Images", Modifier.padding(16.dp))
        error?.let { ScreenMessage("Could not load images: $it", isError = true) }
        if (status.isNotEmpty()) ScreenMessage(status)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (images.isEmpty()) item { EmptyState(AppIcon.Drawable(R.drawable.ic_image), "No uploaded images.") }
            items(images) { image ->
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(image.campsiteName.ifEmpty { "Unnamed campsite" }, style = MaterialTheme.typography.titleSmall)
                        LinkedPhoto(
                            link = image.url.trim().takeIf { CampsitePhotos.isPhotoLink(it) },
                            description = "Photo of ${image.campsiteName}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(MaterialTheme.shapes.medium),
                        ) {
                            EmptyState(AppIcon.Drawable(R.drawable.ic_image), "No picture to show")
                        }
                        Text(image.url, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { pending = image }) { Text("Remove image") }
                    }
                }
            }
        }
    }

    val current = pending
    if (current != null) {
        ConfirmDialog(
            title = "Remove this image?",
            text = current.url,
            confirmLabel = "Remove",
            onConfirm = {
                pending = null
                AdminRepository().removeImage(current.campsiteId, current.url) { result ->
                    status = result.fold({ "Image removed" }, { it.message ?: "Could not remove" })
                }
            },
            onDismiss = { pending = null },
        )
    }
}

/** US 03.08.01: the log of every notification. */
@Composable
private fun AdminNotificationsScreen(modifier: Modifier = Modifier) {
    var notifications by remember { mutableStateOf<List<Notification>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val registration = NotificationRepository().listenAll(
            onResult = {
                notifications = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    val sorted = remember(notifications) { NotificationRules.newestFirst(notifications) }
    // Show senders and recipients by name, not ID
    val names = rememberUserNames(notifications.flatMap { listOf(it.senderId, it.recipientId) })

    Column(modifier = modifier) {
        error?.let { ScreenMessage("Could not load notifications: $it", isError = true) }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item { Text("All notifications (${sorted.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp)) }
            items(sorted) { notification ->
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(notification.message)
                        Text(
                            "From ${UserNames.label(notification.senderId, names)} to " +
                                "${UserNames.label(notification.recipientId, names)}, ${formatDateTime(notification.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

/** US 03.12.01: the log of every message. */
@Composable
private fun AdminMessagesScreen(modifier: Modifier = Modifier) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val registration = MessageRepository().listenAll(
            onResult = {
                messages = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    val sorted = remember(messages) { MessageRules.newestFirst(messages) }
    // Show senders and recipients by name, not ID
    val names = rememberUserNames(messages.flatMap { listOf(it.senderId, it.recipientId) })

    Column(modifier = modifier) {
        error?.let { ScreenMessage("Could not load messages: $it", isError = true) }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                Text(
                    "All owner messages (${sorted.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            items(sorted) { message ->
                SpinachCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(message.text)
                        Text(
                            "${message.campsiteName.ifEmpty { "Campsite" }}: ${UserNames.label(message.senderId, names)} to " +
                                "${UserNames.label(message.recipientId, names)}, ${
                                formatDateTime(
                                    message.createdAt
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}


    /**
     * US 03.09.01 and US 03.10.01
     *
     * Displays ratings and written reviews for campsite moderation.
     * Admins can select a campsite and remove individual ratings
     * or written reviews that violate application policy.
     *
     * Confirmation is required before a removal is performed.
     *
     * @param modifier Modifier for the screen layout.
     *
     * Created with the help of ChatGPT, OpenAI,
     * "CMPUT 301 Admin Ratings and Reviews",
     * November 28, 2026.
     */
    @Composable
    private fun AdminRatingsReviewsScreen(
        modifier: Modifier = Modifier
    ) {
        val repository = remember { AdminRepository() }

        // All campsites available to the admin
        var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }

        // Campsite currently being moderated
        var selectedCampsite by remember {mutableStateOf<Campsite?>(null) }

        // Individual ratings and reviews for the campsite
        var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }

        // Feedback displayed to the admin
        var error by remember { mutableStateOf<String?>(null) }

        var status by remember { mutableStateOf("") }
        // Prevents repeated removal requests
        var busy by remember { mutableStateOf(false) }

        // Review and action: true = rating, false = comment
        var pendingRemoval by remember { mutableStateOf<Pair<Review, Boolean>?>(null) }

        // Show reviewers by name, not ID
        val reviewerNames = rememberUserNames(reviews.map { it.authorId })

        // Load available campsites from Firestore
        DisposableEffect(Unit) {
            val listener = repository.listenCampsites(
                onResult = { campsites = it
                },
                onError = {
                    error = it.message ?: "Could not load campsites"
                }
            )

            // Stop listening when leaving the screen
            onDispose { listener.remove() }
        }

        // Load reviews whenever the selected campsite changes
        DisposableEffect(selectedCampsite?.id) {
            val campsite = selectedCampsite

            reviews = emptyList() // Clear reviews from old campsite

            if (campsite == null) {
                onDispose { }
            } else {
                val listener: ListenerRegistration =
                    repository.listenCampsiteReviews(
                        campsiteId = campsite.id,
                        onResult = {
                            reviews = it // Automatically refresh the list
                            error = null
                        },
                        onError = {
                            error = it.message
                                ?: "Could not load reviews"
                        }
                    )

                onDispose {
                    listener.remove() // Clean up Firestore listener
                }
            }
        }

        Column(modifier = modifier) {
            PageTitle(
                "Moderate ratings and reviews",
                modifier = Modifier.padding(16.dp)
            )

            // Show errors or success messages
            error?.let {
                ScreenMessage(it, isError = true)
            }

            if (status.isNotBlank()) {
                ScreenMessage(status)
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (selectedCampsite == null) {

                    // First display all campsites
                    item {
                        Text(
                            "Select a campsite:",
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    if (campsites.isEmpty()) {
                        item {
                            Text("No campsites found.")
                        }
                    }

                    items(campsites) { campsite ->
                        OutlinedButton(
                            onClick = { selectedCampsite = campsite
                                error = null
                                status = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text(campsite.name.ifBlank {
                                    "Unnamed campsite"
                                }
                            )
                        }
                    }

                } else {

                    // Button to return to the campsite list
                    item {
                        TextButton(
                            onClick = {
                                selectedCampsite = null
                                reviews = emptyList()
                                error = null
                                status = ""
                            }
                        ) {
                            Text("Choose another campsite")
                        }
                    }

                    // Show the selected campsite's name
                    item {
                        Text(
                            selectedCampsite?.name.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    // Hide ratings/reviews already removed
                    val visibleReviews = reviews.filter {
                        it.rating in 1..5 || it.comment.isNotBlank()
                    }

                    if (visibleReviews.isEmpty()) {
                        item {
                            Text(
                                "No ratings or reviews to moderate.",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    // Display each entrant's rating and written review
                    items(
                        visibleReviews,
                        key = { it.id }
                    ) { review ->

                        SpinachCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 4.dp
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement =
                                    Arrangement.spacedBy(8.dp)
                            ) {

                                // Identify who submitted the content
                                Text(
                                    "Reviewer: ${UserNames.label(review.authorId, reviewerNames)}",
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // US 03.09.01: Remove a numerical rating
                                if (review.rating in 1..5) {
                                    Text("Rating: ${review.rating}/5")

                                    OutlinedButton(enabled = !busy, onClick = { pendingRemoval = review to true
                                        }
                                    ) { Text("Remove rating")
                                    }
                                }

                                // US 03.10.01: Remove a written review
                                if (review.comment.isNotBlank()) { Text(review.comment)

                                    OutlinedButton(
                                        enabled = !busy,
                                        onClick = { pendingRemoval = review to false
                                        }
                                    ) { Text("Remove review")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ask the admin to confirm before removing content
        val pending = pendingRemoval

        if (pending != null) {
            val (review, removeRating) = pending

            ConfirmDialog(
                title = if (removeRating) { "Remove this rating?"
                } else { "Remove this written review?"
                },
                text = if (removeRating) { "This removes the score from the campsite average." } else { "This removes the comment but keeps the rating." },

                confirmLabel = "Remove",
                onConfirm = {
                    pendingRemoval = null

                    val campsiteId = selectedCampsite?.id.orEmpty()

                    if (campsiteId.isBlank() || review.id.isBlank()) {
                        error = "Unable to identify this review"
                    } else { busy = true // Disable duplicate actions
                        status = ""

                        // Handle the result of the Firebase operation
                        val finished: (Result<Unit>) -> Unit = { result ->
                            busy = false

                            result.fold(
                                onSuccess = { error = null
                                    status = if (removeRating) { "Rating removed successfully"
                                    } else { "Review removed successfully"
                                    }
                                },
                                onFailure = { error = it.message
                                        ?: "Could not remove content"
                                }
                            )
                        }

                        // Call the correct repository function
                        if (removeRating) { repository.removeRating(campsiteId,review.id,finished)
                        } else {
                            repository.removeReview(campsiteId, review.id, finished)
                        }
                    }
                },
                onDismiss = {
                    pendingRemoval = null // Cancel without changing data
                }
            )
        }
    }


