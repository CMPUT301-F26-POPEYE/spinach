package com.example.spinach.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.EntrantMessageRepository
import com.example.spinach.Message
import com.example.spinach.ui.theme.SpinachTheme



/**
 * OwnerMessagesScreen
 * Lists the messages entrants sent to a campsite owner, newest first.
 * Loads them from Firebase and keeps the list up to date.
 *
 * To cover:
 * - US 01.14.01 As an entrant, I want to message the campsite owner for a reservation that I have.
 *   (the owner side of it: the owner can see the message)
 *
 * @param ownerId The id of the signed-in owner.
 * @param modifier Modifier used for the screen layout.
 * @param repository Repository used to load the messages.
 */
@Composable
fun OwnerMessagesScreen(
    ownerId: String,
    modifier: Modifier = Modifier,
    repository: EntrantMessageRepository = remember { EntrantMessageRepository() },
) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    // listen while the screen is open, stop when it goes away
    DisposableEffect(ownerId) {
        val registration = repository.listenForOwner(
            ownerId = ownerId,
            onResult = {
                messages = it
                error = null
            },
            onError = { error = it.message ?: "Unknown error" },
        )
        onDispose { registration.remove() }
    }

    OwnerMessagesContent(messages = messages, error = error, modifier = modifier)
}

/**
 * Shows the list of messages, or a note when there are none.
 *
 * @param messages The messages to show, newest first.
 * @param error Error message to display, if any.
 * @param modifier Modifier used for the screen layout.
 */
@Composable
fun OwnerMessagesContent(
    messages: List<Message>,
    error: String?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        item {
            Text(
                text = "Messages from entrants (${messages.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
        if (error != null) {
            item {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        if (messages.isEmpty()) {
            item {
                Text(
                    text = "You have no messages yet.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        } else {
            items(messages) { message -> MessageCard(message) }
        }
    }
}

// One message: the campsite it is about, when it was sent and the text
@Composable
private fun MessageCard(message: Message) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = message.campsiteName.ifEmpty { "Unnamed campsite" },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = formatDateTime(message.createdAt),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OwnerMessagesPreview() {
    SpinachTheme {
        OwnerMessagesContent(
            messages = listOf(
                Message(
                    campsiteName = "Lakeside Site 4",
                    text = "What time is check in?",
                    createdAt = 1_795_000_000_000L,
                ),
            ),
            error = null,
        )
    }
}
