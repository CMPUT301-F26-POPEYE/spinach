package com.example.spinach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.spinach.ui.AccessibilityScreen
import com.example.spinach.ui.AdminApp
import com.example.spinach.ui.EntrantApp
import com.example.spinach.ui.OwnerApp
import com.example.spinach.ui.UserLoginScreen
import com.example.spinach.ui.UserProfileOptions
import com.example.spinach.ui.theme.SpinachTheme

// The screens opened from the app menu. They cover the current role's screens.
private enum class MenuScreen { PROFILE, ACCESSIBILITY }

class MainActivity : ComponentActivity() {
    private val motionScale = AppMotionScale()

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        motionScale.readSystemScale(this)
        // US 01.15.01: every animation in the app, dialogs included, gets its speed from motionScale
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(motionScale, lifecycle)
        setContent(parent = recomposer) {
            var user by remember { mutableStateOf<User?>(null) }
            // Kept outside the theme so a change redraws every screen. Logged out uses the defaults.
            var accessibility by remember(user) {
                mutableStateOf(user?.accessibility ?: AccessibilitySettings())
            }
            SideEffect { motionScale.reduceMotion = accessibility.reduceMotion }

            SpinachTheme(accessibility = accessibility) {
                val context = LocalContext.current
                val deviceId = remember { User.readDeviceId(context) }
                var activeRole by remember { mutableStateOf(User.Role.ENTRANT) }
                var menuScreen by remember { mutableStateOf<MenuScreen?>(null) }
                val ownerId = user?.id.orEmpty()

                var campsites by remember { mutableStateOf(emptyList<Campsite>()) }
                LaunchedEffect(ownerId) {
                    campsites = emptyList()
                    if (ownerId.isNotBlank()) CampsiteRepository().ownerCampsites { campsites = it }
                }

                // US 03.11.01: admins are the accounts listed in the Firestore "admins"
                // collection, so their roles are matched to that list after logging in.
                // If the check fails, for example offline, the roles are left as they are.
                LaunchedEffect(ownerId) {
                    val signedIn = user ?: return@LaunchedEffect
                    AccountRepository().isAdmin(signedIn.id).addOnSuccessListener { isAdmin ->
                        if (user === signedIn && signedIn.syncAdminRole(isAdmin)) {
                            activeRole = signedIn.activeRole
                            UserRepository().save(signedIn)
                        }
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    val current = user
                    if (current == null) {
                        UserLoginScreen(
                            onLoggedIn = {
                                user = it
                                activeRole = it.activeRole
                                menuScreen = null
                            },
                            modifier = modifier,
                        )
                    } else {
                        // Saved so the role is still selected on the next launch.
                        fun switchRole(role: User.Role) {
                            menuScreen = null
                            if (role != current.activeRole && current.switchRole(role)) {
                                activeRole = role
                                UserRepository().save(current)
                            }
                        }

                        BackHandler(enabled = menuScreen != null) { menuScreen = null }
                        Column(modifier = modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Bookers have one role, so they have nothing to switch to.
                                val roles = listOf(User.Role.OWNER, User.Role.ENTRANT, User.Role.ADMIN)
                                    .filter { current.hasRole(it) }
                                if (roles.size > 1) {
                                    roles.forEach { role ->
                                        OutlinedButton(
                                            onClick = { switchRole(role) },
                                            contentPadding = PaddingValues(horizontal = 4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(role.name.lowercase().replaceFirstChar { it.uppercase() })
                                        }
                                    }
                                }
                                if (menuScreen == null) {
                                    AppMenu(onOpen = { menuScreen = it })
                                } else {
                                    TextButton(onClick = { menuScreen = null }) { Text("Back to app") }
                                }
                            }
                            when {
                                menuScreen == MenuScreen.PROFILE -> UserProfileOptions(
                                    user = current,
                                    deviceId = deviceId,
                                    onRoleChanged = { activeRole = it },
                                    onLoggedOut = { user = null },
                                    onProfileDeleted = { user = null },
                                    modifier = Modifier.weight(1f),
                                )
                                // US 01.15.01
                                menuScreen == MenuScreen.ACCESSIBILITY -> AccessibilityScreen(
                                    user = current,
                                    settings = accessibility,
                                    onSettingsChange = { accessibility = it },
                                    modifier = Modifier.weight(1f),
                                )
                                activeRole == User.Role.OWNER -> OwnerApp(
                                    ownerId = current.id,
                                    campsites = campsites,
                                    modifier = Modifier.weight(1f),
                                )
                                // US 03.01.01 to 03.08.01, 03.12.01
                                activeRole == User.Role.ADMIN -> AdminApp(modifier = Modifier.weight(1f))
                                // Search, lotteries, reservations and the policy screen
                                else -> EntrantApp(entrantId = current.id, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        motionScale.readSystemScale(this)
        LotteryRepository().drawDueLotteries()
    }
}

// The menu every role can open, with the profile and the accessibility settings (US 01.15.01).
@Composable
private fun AppMenu(onOpen: (MenuScreen) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    fun open(screen: MenuScreen) {
        expanded = false
        onOpen(screen)
    }

    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = "Open app menu" },
        ) {
            Text("Menu")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Profile") },
                onClick = { open(MenuScreen.PROFILE) },
                modifier = Modifier.semantics { contentDescription = "Profile" },
            )
            DropdownMenuItem(
                text = { Text("Accessibility") },
                onClick = { open(MenuScreen.ACCESSIBILITY) },
                modifier = Modifier.semantics { contentDescription = "Accessibility settings" },
            )
        }
    }
}
