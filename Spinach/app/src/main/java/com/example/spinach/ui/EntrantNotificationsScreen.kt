package com.example.spinach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.EntrantNotificationRepository
import com.example.spinach.EntrantNotifications
import com.example.spinach.Notification
import com.example.spinach.NotificationRules
import com.example.spinach.UserNames
import com.example.spinach.ui.theme.SpinachTheme

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "i'd also like a page where entrants can see their notifications and the name of the user who sent them, not just the id"

/**
 * Shows the notifications an entrant received, newest first, with the name of who sent
 * each one. Notifications that were unread when the page opened are marked "New", and
 * are then marked as read.
 *
 * @param entrantId The ID of the signed-in entrant.
 * @param modifier Modifier used for the screen layout.
 * @param repository Repository used to load notifications and sender names.
 */
@Composable
fun EntrantNotificationsScreen(
    entrantId: String,
    modifier: Modifier = Modifier,
    repository: EntrantNotificationRepository = remember { EntrantNotificationRepository() },
) {
    var notifications by remember { mutableStateOf<List<Notification>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val names = rememberUserNames(notifications.map { it.senderId })
    // the notifications that were unread when the page opened, so they still show as new
    var newIds by remember { mutableStateOf<Set<String>?>(null) }

    DisposableEffect(entrantId) {
        val registration = repository.listenForRecipient(
            recipientId = entrantId,
            onResult = { loaded ->
                notifications = loaded
                error = null
                if (newIds == null) {
                    val unread = EntrantNotifications.unreadIds(loaded)
                    newIds = unread
                    repository.markRead(unread)
                }
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    EntrantNotificationsContent(
        notifications = notifications,
        names = names,
        newIds = newIds.orEmpty(),
        error = error,
        modifier = modifier,
    )
}

/**
 * Lists the entrant's notifications, newest first.
 *
 * @param notifications The entrant's notifications.
 * @param names Sender names by user ID.
 * @param newIds Notifications to mark as new, besides any that are still unread.
 * @param error Error message to display, if any.
 * @param modifier Modifier used for the screen layout.
 */
@Composable
fun EntrantNotificationsContent(
    notifications: List<Notification>,
    names: Map<String, String>,
    newIds: Set<String>,
    error: String?,
    modifier: Modifier = Modifier,
) {
    val sorted = remember(notifications) { NotificationRules.newestFirst(notifications) }

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        item {
            Text(
                text = "My notifications (${sorted.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
        if (error != null) {
            item {
                Text(
                    text = "Could not load notifications: $error",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        if (sorted.isEmpty()) {
            item { Text("You have no notifications yet.", modifier = Modifier.padding(horizontal = 16.dp)) }
        } else {
            items(sorted, key = { it.id }) { notification ->
                NotificationCard(
                    notification = notification,
                    senderName = UserNames.label(notification.senderId, names),
                    isNew = notification.id in newIds || !notification.read,
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: Notification, senderName: String, isNew: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "From $senderName",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (isNew) {
                    Text(
                        text = "New",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Text(notification.message, style = MaterialTheme.typography.bodyMedium)
            Text(formatDateTime(notification.createdAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EntrantNotificationsPreview() {
    SpinachTheme {
        EntrantNotificationsContent(
            notifications = listOf(
                Notification(id = "n1", senderId = "o1", message = "The draw is on Friday", createdAt = 1_794_441_600_000L),
                Notification(id = "n2", senderId = "o2", message = "Bring your own firewood", createdAt = 1_794_528_000_000L, read = true),
            ),
            names = mapOf("o1" to "Talha Owner", "o2" to ""),
            newIds = setOf("n1"),
            error = null,
        )
    }
}
