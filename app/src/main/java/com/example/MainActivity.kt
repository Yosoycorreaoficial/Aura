package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.SpatialAuraAudioEngine
import com.example.audio.SpatialHapticsController
import com.example.audio.SpatialOrientationTracker
import com.example.data.AuraRepository
import com.example.data.signOutUser
import com.example.model.PortalCodeGenerator
import com.example.model.UiState
import com.example.ui.components.QrPortalDialog
import com.example.ui.screens.AuraPlayerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OndaAuraTheme
import com.example.viewmodel.AuraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_COMMUNITY = "community"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    NavTab(ROUTE_COMMUNITY, R.string.nav_community, Icons.Filled.Public, Icons.Outlined.Public, "nav_community"),
    NavTab(ROUTE_STUDIO, R.string.nav_studio, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_studio"),
    NavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    private var pendingPortalCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePortalIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            OndaAuraTheme {
                AuraAppRoot(
                    pendingPortalCode = pendingPortalCode,
                    onConsumePortalCode = { pendingPortalCode = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePortalIntent(intent)
    }

    private fun handlePortalIntent(intent: Intent?) {
        val data = intent?.data?.toString() ?: return
        pendingPortalCode = PortalCodeGenerator.extractCode(data)
    }
}

@Composable
private fun AuraAppRoot(
    pendingPortalCode: String?,
    onConsumePortalCode: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAuraApp(
                currentUserId = uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Explorador",
                photoUrl = user.photoUrl?.toString(),
                pendingPortalCode = pendingPortalCode,
                onConsumePortalCode = onConsumePortalCode
            )
        }
    }
}

@Composable
private fun AuthenticatedAuraApp(
    currentUserId: String,
    displayName: String,
    photoUrl: String?,
    pendingPortalCode: String?,
    onConsumePortalCode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val viewModel: AuraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AuraViewModel(
                    repository = AuraRepository(db),
                    currentUserId = currentUserId,
                    audioEngine = SpatialAuraAudioEngine(),
                    orientationTracker = SpatialOrientationTracker(app),
                    hapticsController = SpatialHapticsController(app)
                )
            }
        }
    )

    val publicAurasState by viewModel.publicAurasState.collectAsStateWithLifecycle()
    val myAurasState by viewModel.myAurasState.collectAsStateWithLifecycle()
    val savedAurasState by viewModel.savedAurasState.collectAsStateWithLifecycle()
    val receivedAurasState by viewModel.receivedAurasState.collectAsStateWithLifecycle()
    val resonatedIds by viewModel.resonatedIds.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val selectedVibeFilter by viewModel.selectedVibeFilter.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val activePlayerAura by viewModel.activePlayerAura.collectAsStateWithLifecycle()
    val qrDialogAura by viewModel.qrDialogAura.collectAsStateWithLifecycle()
    val isScannerOpen by viewModel.isScannerOpen.collectAsStateWithLifecycle()
    val isResolvingPortal by viewModel.isResolvingPortal.collectAsStateWithLifecycle()
    val isAudioPlaying by viewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val liveAzimuthDeg by viewModel.liveAzimuthDeg.collectAsStateWithLifecycle()
    val liveSceneAzimuthDeg by viewModel.liveSceneAzimuthDeg.collectAsStateWithLifecycle()
    val liveElevation by viewModel.liveElevation.collectAsStateWithLifecycle()
    val liveAmplitude by viewModel.liveAmplitude.collectAsStateWithLifecycle()
    val deviceHeadingDeg by viewModel.deviceHeadingDeg.collectAsStateWithLifecycle()
    val motionEnergy by viewModel.motionEnergy.collectAsStateWithLifecycle()
    val ambientLightLux by viewModel.ambientLightLux.collectAsStateWithLifecycle()
    val isNearField by viewModel.isNearField.collectAsStateWithLifecycle()
    val suggestedPosture by viewModel.suggestedPosture.collectAsStateWithLifecycle()
    val isSensorEnabled by viewModel.isSensorEnabled.collectAsStateWithLifecycle()

    val savedIds = remember(savedAurasState) {
        (savedAurasState as? UiState.Success)?.data?.map { it.auraId }?.toSet().orEmpty()
    }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(pendingPortalCode) {
        if (!pendingPortalCode.isNullOrBlank()) {
            viewModel.resolvePortalCode(pendingPortalCode)
            onConsumePortalCode()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_COMMUNITY

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && activePlayerAura == null && !isScannerOpen) {
                        NavigationBar(
                            containerColor = DeepIndigoSurface.copy(alpha = 0.96f),
                            contentColor = LuminousWhite,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MAIN_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianVoid,
                                        selectedTextColor = AuraCyan,
                                        indicatorColor = AuraCyan,
                                        unselectedIconColor = MistSecondary,
                                        unselectedTextColor = MistSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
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
                            containerColor = DeepIndigoSurface,
                            contentColor = LuminousWhite,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            MAIN_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsidianVoid,
                                        selectedTextColor = AuraCyan,
                                        indicatorColor = AuraCyan,
                                        unselectedIconColor = MistSecondary,
                                        unselectedTextColor = MistSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_COMMUNITY,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable(ROUTE_COMMUNITY) {
                            CommunityScreen(
                                publicAurasState = publicAurasState,
                                resonatedIds = resonatedIds,
                                savedIds = savedIds,
                                selectedVibeFilter = selectedVibeFilter,
                                onSelectVibeFilter = viewModel::selectVibeFilter,
                                onOpenPlayer = viewModel::openPlayer,
                                onRemixInStudio = { aura ->
                                    viewModel.loadAuraIntoStudio(aura)
                                    navigateToTab(ROUTE_STUDIO)
                                },
                                onOpenStudio = { navigateToTab(ROUTE_STUDIO) },
                                onOpenQrScanner = viewModel::openQrScanner,
                                onQrClick = viewModel::openQrDialog,
                                onToggleResonance = viewModel::toggleResonance,
                                onToggleSaved = viewModel::toggleSaved
                            )
                        }

                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                draft = draft,
                                isPlaying = isAudioPlaying && activePlayerAura == null,
                                isSensorEnabled = isSensorEnabled,
                                isSensorAvailable = viewModel.isSensorAvailable,
                                hasLightSensor = viewModel.hasLightSensor,
                                liveAzimuthDeg = liveAzimuthDeg,
                                liveSceneAzimuthDeg = liveSceneAzimuthDeg,
                                liveElevation = liveElevation,
                                liveAmplitude = liveAmplitude,
                                suggestedPosture = suggestedPosture,
                                motionEnergy = motionEnergy,
                                ambientLightLux = ambientLightLux,
                                isNearField = isNearField,
                                isPublishing = isPublishing,
                                onUpdateDraft = viewModel::updateDraft,
                                onSelectScene = viewModel::selectSceneInStudio,
                                onExploreRandomFlow = viewModel::exploreRandomFlow,
                                onCalibrateFront = viewModel::calibrateFrontHere,
                                onTogglePreview = viewModel::toggleStudioPreview,
                                onToggleSensor = viewModel::toggleSensorTracking,
                                onPublish = {
                                    viewModel.publishDraft {
                                        viewModel.stopAudio()
                                        navigateToTab(ROUTE_COMMUNITY)
                                    }
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                userDisplayName = displayName,
                                userPhotoUrl = photoUrl,
                                userProfile = userProfile,
                                myAurasState = myAurasState,
                                savedAurasState = savedAurasState,
                                receivedAurasState = receivedAurasState,
                                onOpenPlayer = viewModel::openPlayer,
                                onOpenSavedAura = viewModel::openSavedAura,
                                onQrClick = viewModel::openQrDialog,
                                onToggleVisibility = viewModel::toggleVisibility,
                                onDeleteAura = viewModel::deleteAura,
                                onSignOut = {
                                    viewModel.prepareSignOut()
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activePlayerAura != null,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            activePlayerAura?.let { aura ->
                val isResonated = resonatedIds.contains(aura.id)
                val isSaved = savedIds.contains(aura.id)
                AuraPlayerScreen(
                    aura = aura,
                    isPlaying = isAudioPlaying,
                    isResonated = isResonated,
                    isSaved = isSaved,
                    liveAzimuthDeg = liveAzimuthDeg,
                    liveSceneAzimuthDeg = liveSceneAzimuthDeg,
                    liveElevation = liveElevation,
                    liveAmplitude = liveAmplitude,
                    deviceHeadingDeg = deviceHeadingDeg,
                    motionEnergy = motionEnergy,
                    isNearField = isNearField,
                    isSensorEnabled = isSensorEnabled,
                    onClose = viewModel::closePlayer,
                    onTogglePlay = viewModel::togglePlayerPlayback,
                    onToggleSensor = viewModel::toggleSensorTracking,
                    onCalibrateFront = viewModel::calibrateFrontHere,
                    onToggleResonance = { viewModel.toggleResonance(aura) },
                    onToggleSaved = { viewModel.toggleSaved(aura, isSaved) },
                    onOpenQr = { viewModel.openQrDialog(aura) },
                    onRemixInStudio = {
                        viewModel.loadAuraIntoStudio(aura)
                        navigateToTab(ROUTE_STUDIO)
                    },
                    onUpdateSpatialTuning = { dist, speed, az, zone, posture, haptics, scLvl, scOpen, scDens, scAz ->
                        viewModel.updatePlayerSpatialTuning(
                            distanceMeters = dist,
                            orbitSpeed = speed,
                            azimuthDeg = az,
                            bodyZone = zone,
                            bodyPosture = posture,
                            hapticsEnabled = haptics,
                            sceneLevel = scLvl,
                            sceneOpenness = scOpen,
                            sceneDensity = scDens,
                            sceneAzimuthDeg = scAz
                        )
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = isScannerOpen,
            enter = fadeIn() + slideInVertically { it / 10 },
            exit = fadeOut() + slideOutVertically { it / 10 }
        ) {
            QrScannerScreen(
                isResolving = isResolvingPortal,
                onCodeDetected = viewModel::resolvePortalCode,
                onClose = viewModel::closeQrScanner
            )
        }

        qrDialogAura?.let { aura ->
            QrPortalDialog(
                aura = aura,
                onDismiss = viewModel::closeQrDialog,
                onCopied = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }
    }
}
