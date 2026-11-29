package com.example.spinach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spinach.Lottery
import com.example.spinach.ui.theme.SpinachTheme



private sealed interface EntrantScreen {
    data object Home : EntrantScreen
    data object Reservations : EntrantScreen
    data object Lotteries : EntrantScreen
    data class Confirm(val lottery: Lottery) : EntrantScreen
}

private fun entrantBackTarget(screen: EntrantScreen): EntrantScreen = when (screen) {
    is EntrantScreen.Confirm -> EntrantScreen.Lotteries
    else -> EntrantScreen.Home
}

/**
 * EntrantApp
 * The entrant side of the app, like OwnerApp is the owner side.
 *
 * To cover: US 01.06.01, US 01.07.01, US 01.05.01, US 01.02.02, US 01.03.01, US 01.03.02
 *
 * @param entrantId The id of the signed-in entrant (the Firebase uid, like ownerId).
 */
@Composable
fun EntrantApp(entrantId: String, modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf<EntrantScreen>(EntrantScreen.Home) }
    val current = screen
    // This code was produced partly by Claude Sonnet 5.5, 6/11/2026 over the prompt
    //"Help me step by step by explaining the logic and working behind how i can make the ui for this"
    BackHandler(enabled = current != EntrantScreen.Home) { screen = entrantBackTarget(current) }

    Column(modifier = modifier.fillMaxSize()) {
        if (current != EntrantScreen.Home) {
            TextButton(
                onClick = { screen = entrantBackTarget(current) },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Text("Back")
            }
        }
        when (current) {
            EntrantScreen.Home -> EntrantHomeScreen(
                onOpenReservations = { screen = EntrantScreen.Reservations },
                onOpenLotteries = { screen = EntrantScreen.Lotteries },
                modifier = Modifier.weight(1f),
            )
            EntrantScreen.Reservations -> EntrantReservationsScreen(
                entrantId = entrantId,
                modifier = Modifier.weight(1f),
            )
            EntrantScreen.Lotteries -> EntrantLotteriesScreen(
                entrantId = entrantId,
                onReserve = { screen = EntrantScreen.Confirm(it) },
                modifier = Modifier.weight(1f),
            )
            is EntrantScreen.Confirm -> ConfirmReservationScreen(
                entrantId = entrantId,
                lottery = current.lottery,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EntrantHomeScreen(
    onOpenReservations: () -> Unit,
    onOpenLotteries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Entrant", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = onOpenReservations, modifier = Modifier.fillMaxWidth()) {
            Text("My reservations")
        }
        OutlinedButton(onClick = onOpenLotteries, modifier = Modifier.fillMaxWidth()) {
            Text("My lotteries")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EntrantAppPreview() {
    SpinachTheme {
        EntrantApp(entrantId = "preview")
    }
}