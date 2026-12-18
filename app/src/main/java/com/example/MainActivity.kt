package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDestination
import com.example.data.AppLanguage
import com.example.data.stringsFor
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.ui.components.GramConnectTopHeader
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RegisterComplaintScreen
import com.example.ui.screens.TrackComplaintScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.GramConnectTheme
import com.example.ui.theme.MintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGreenTint
import com.example.ui.theme.TextMuted
import com.example.viewmodel.GramConnectViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or any Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val vm: GramConnectViewModel = viewModel(factory = GramConnectViewModel.factory(applicationContext))
            val state by vm.uiState.collectAsStateWithLifecycle()

            GramConnectTheme(isKannada = state.language == AppLanguage.KANNADA) {
                GramConnectApp(vm = vm)
            }
        }
    }
}

private data class NavItem(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun GramConnectApp(vm: GramConnectViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val state by vm.uiState.collectAsStateWithLifecycle()
    val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()
    val isListening by vm.isListening.collectAsStateWithLifecycle()
    val isMuted by vm.isMuted.collectAsStateWithLifecycle()
    val strings = remember(state.language) { stringsFor(state.language) }

    // Keep Firebase Auth state synchronized cleanly
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            vm.syncAuthUser(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google auto sign-in on startup (non-blocking)
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { vm.syncAuthUser(Firebase.auth.currentUser) },
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Play warm initial welcoming voice greeting once on first app entry
    LaunchedEffect(Unit) {
        vm.triggerInitialWelcomeVoice()
    }

    // Handle back button on secondary destinations to return smoothly to Home
    BackHandler(enabled = state.currentDestination != AppDestination.HOME) {
        vm.navigateTo(AppDestination.HOME)
    }

    val navItems = remember(strings) {
        listOf(
            NavItem(AppDestination.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavItem(AppDestination.REGISTER, strings.navRegister, Icons.Rounded.EditNote, Icons.Outlined.EditNote, "nav_register"),
            NavItem(AppDestination.TRACK, strings.navTrack, Icons.Rounded.Search, Icons.Outlined.Search, "nav_track"),
            NavItem(AppDestination.ASSISTANT, strings.navAssistant, Icons.Rounded.Mic, Icons.Outlined.Mic, "nav_assistant"),
            NavItem(AppDestination.ADMIN, strings.navAdmin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin")
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = MintSurface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                GramConnectTopHeader(
                    strings = strings,
                    language = state.language,
                    isSignedIn = state.userUid != null,
                    isAdmin = state.isAdmin,
                    onLanguageChange = vm::setLanguage,
                    onLogoClick = { vm.navigateTo(AppDestination.HOME) },
                    onAdminClick = { vm.navigateTo(AppDestination.ADMIN) }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = state.currentDestination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = SoftGreenTint,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = state.currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = SoftGreenTint,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        when (state.currentDestination) {
                            AppDestination.HOME -> HomeScreen(
                                strings = strings,
                                stats = if (state.isAdmin) state.adminStats else state.stats,
                                isSignedIn = state.userUid != null,
                                isAdmin = state.isAdmin,
                                statsLoading = state.statsLoading,
                                onRegisterClick = { vm.navigateTo(AppDestination.REGISTER) },
                                onTrackClick = { vm.navigateTo(AppDestination.TRACK) },
                                onAssistantClick = { vm.navigateTo(AppDestination.ASSISTANT) }
                            )

                            AppDestination.REGISTER -> RegisterComplaintScreen(
                                strings = strings,
                                isKannada = state.language == AppLanguage.KANNADA,
                                isSignedIn = state.userUid != null,
                                authError = state.authError,
                                formState = state.registration,
                                onAuthSuccess = { vm.syncAuthUser(Firebase.auth.currentUser) },
                                onAuthError = vm::setAuthError,
                                onFullNameChange = vm::updateFullName,
                                onMobileChange = vm::updateMobile,
                                onVillageChange = vm::updateVillage,
                                onGramPanchayatChange = vm::updateGramPanchayat,
                                onDistrictChange = vm::updateDistrict,
                                onTalukChange = vm::updateTaluk,
                                onCategoryChange = vm::updateCategory,
                                onDescriptionChange = vm::updateDescription,
                                onImageSelected = vm::onImageSelected,
                                onRemoveImage = vm::removeSelectedImage,
                                onSubmit = vm::submitComplaint,
                                onTrackComplaint = vm::jumpToTrackWithComplaint,
                                onResetForm = vm::resetRegistrationForm
                            )

                            AppDestination.TRACK -> TrackComplaintScreen(
                                strings = strings,
                                isKannada = state.language == AppLanguage.KANNADA,
                                isSignedIn = state.userUid != null,
                                authError = state.authError,
                                trackState = state.track,
                                recentComplaints = if (state.isAdmin) state.adminComplaints else state.myComplaints,
                                onAuthSuccess = { vm.syncAuthUser(Firebase.auth.currentUser) },
                                onAuthError = vm::setAuthError,
                                onIdChange = vm::updateTrackId,
                                onMobileChange = vm::updateTrackMobile,
                                onTrackClick = vm::searchComplaint,
                                onSelectRecent = vm::fillAndTrack
                            )

                            AppDestination.ASSISTANT -> VoiceAssistantScreen(
                                strings = strings,
                                messages = state.messages,
                                inputText = state.assistantInput,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                isMuted = isMuted,
                                isThinking = state.assistantThinking,
                                isRecognitionAvailable = vm.voiceEngine.isRecognitionAvailable,
                                errorMessage = state.assistantError,
                                onInputChange = vm::updateAssistantInput,
                                onMicClick = vm::toggleVoiceListening,
                                onRepeatClick = vm::repeatLastAssistantMessage,
                                onMuteToggle = vm::toggleMute,
                                onSendClick = { vm.sendAssistantMessage() },
                                onQuickPromptClick = { vm.sendAssistantMessage(it) },
                                onEnterScreen = vm::triggerInitialWelcomeVoice
                            )

                            AppDestination.ADMIN -> AdminDashboardScreen(
                                strings = strings,
                                isKannada = state.language == AppLanguage.KANNADA,
                                isSignedIn = state.userUid != null,
                                isAdmin = state.isAdmin,
                                userEmail = state.userEmail,
                                authError = state.authError,
                                adminStats = state.adminStats,
                                complaints = state.adminComplaints,
                                adminState = state.admin,
                                onAuthSuccess = { vm.syncAuthUser(Firebase.auth.currentUser) },
                                onAuthError = vm::setAuthError,
                                onBeforeSignOut = vm::stopFirestoreListeners,
                                onSignOutComplete = { vm.syncAuthUser(null) },
                                onSearchChange = vm::updateAdminSearch,
                                onCategoryFilter = vm::selectAdminCategory,
                                onStatusFilter = vm::selectAdminStatus,
                                onOpenComplaint = vm::openComplaintDetails,
                                onSaveUpdate = vm::updateComplaintStatus
                            )
                        }
                    }
                }
            }
        }
    }
}
