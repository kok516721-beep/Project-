package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOutUser
import com.example.dama.PieceColor
import com.example.data.DamaRepository
import com.example.data.UiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePrefs
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CpuMatchScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.OnlineMatchScreen
import com.example.ui.screens.ProfileRegistrationScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.theme.SpanDamaTheme
import com.example.ui.viewmodel.ClubViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_LOBBY = "lobby"
private const val ROUTE_RULES = "rules"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_ONLINE_MATCH = "online_match/{matchId}"
private const val ROUTE_CPU_MATCH = "cpu_match/{level}/{timeMin}/{color}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpanDamaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    var appLanguage by remember { mutableStateOf(LanguagePrefs.load(context)) }
    val onLocalLanguageChange: (AppLanguage) -> Unit = { lang ->
        appLanguage = lang
        LanguagePrefs.save(context, lang)
    }

    val isFirebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember(isFirebaseReady) {
        mutableStateOf(if (isFirebaseReady) Firebase.auth.currentUser else null)
    }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onLanguageChange = onLocalLanguageChange,
                onAuthSuccess = {
                    if (isFirebaseReady) {
                        currentUser = Firebase.auth.currentUser
                    }
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedClubApp(
                    currentUserId = uid,
                    suggestedDisplayName = user.displayName ?: "DamaPlayer",
                    appLanguage = appLanguage,
                    onLanguageChanged = onLocalLanguageChange
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedClubApp(
    currentUserId: String,
    suggestedDisplayName: String,
    appLanguage: AppLanguage,
    onLanguageChanged: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val isEn = appLanguage.isEnglish

    val viewModel: ClubViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ClubViewModel(DamaRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.ownProfile.collectAsStateWithLifecycle()
    val prefsState by viewModel.userPreferences.collectAsStateWithLifecycle()
    val onlinePlayersState by viewModel.onlinePlayers.collectAsStateWithLifecycle()
    val topPlayersState by viewModel.topPlayers.collectAsStateWithLifecycle()
    val challengesState by viewModel.myChallenges.collectAsStateWithLifecycle()
    val openChallengesState by viewModel.openChallenges.collectAsStateWithLifecycle()
    val matchesState by viewModel.myMatches.collectAsStateWithLifecycle()
    val liveMatchesState by viewModel.liveMatches.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    // Sync persisted language preference from Firestore
    val prefs = (prefsState as? UiState.Success)?.data
    LaunchedEffect(prefs?.language) {
        val remoteLang = prefs?.language ?: return@LaunchedEffect
        val parsed = AppLanguage.fromCode(remoteLang)
        if (parsed != appLanguage) {
            onLanguageChanged(parsed)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Button(
                        onClick = { signOutUser(credentialManager, scope) },
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Text(if (isEn) "Sign Out" else "အကောင့်မှ ထွက်မည်")
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                ProfileRegistrationScreen(
                    suggestedName = suggestedDisplayName,
                    isBusy = isBusy,
                    errorMessage = actionMessage,
                    onLanguageChange = onLanguageChanged,
                    onCompleteRegistration = { name, avatarIdx ->
                        viewModel.registerOrUpdateProfile(
                            displayName = name,
                            avatarIndex = avatarIdx,
                            languageCode = appLanguage.code
                        )
                    },
                    onSignOutClick = {
                        signOutUser(credentialManager, scope)
                    }
                )
            } else {
                LaunchedEffect(currentUserId) {
                    viewModel.toggleOnline(true)
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LOBBY

                val isMatchFullScreen = currentRoute.startsWith("online_match") ||
                    currentRoute.startsWith("cpu_match")

                // Auto-navigate challenger into match when anyone accepts their pending challenge (direct or open)
                var autoNavigatedMatchIds by remember { mutableStateOf(setOf<String>()) }
                val challenges = (challengesState as? UiState.Success)?.data.orEmpty()
                LaunchedEffect(challenges) {
                    val accepted = challenges.firstOrNull {
                        it.challengerId == currentUserId &&
                            it.status == "accepted" &&
                            !it.matchId.isNullOrBlank() &&
                            it.matchId !in autoNavigatedMatchIds
                    }
                    val targetMatchId = accepted?.matchId
                    if (!targetMatchId.isNullOrBlank()) {
                        autoNavigatedMatchIds = autoNavigatedMatchIds + targetMatchId
                        navController.navigate("online_match/$targetMatchId") {
                            launchSingleTop = true
                        }
                    }
                }

                val prefTime = (prefs?.preferredTimeMinutes ?: 5L).toInt()
                val prefCpu = (prefs?.preferredCpuLevel ?: 3L).toInt()

                val navItems = listOf(
                    Triple(ROUTE_LOBBY, if (isEn) "Play" else "ကစားရန်", Icons.Rounded.SportsEsports to Icons.Outlined.SportsEsports),
                    Triple(ROUTE_RULES, if (isEn) "Rules" else "စည်းမျဉ်း", Icons.AutoMirrored.Rounded.MenuBook to Icons.AutoMirrored.Outlined.MenuBook),
                    Triple(ROUTE_PROFILE, if (isEn) "Profile" else "ပရိုဖိုင်", Icons.Rounded.Person to Icons.Outlined.Person)
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp && !isMatchFullScreen

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(modifier = Modifier.statusBarsPadding()) {
                                navItems.forEach { (route, label, icons) ->
                                    val selected = currentRoute == route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(route) {
                                                popUpTo(ROUTE_LOBBY) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                if (selected) icons.first else icons.second,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (!useRail && !isMatchFullScreen) {
                                    NavigationBar {
                                        navItems.forEach { (route, label, icons) ->
                                            val selected = currentRoute == route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    navController.navigate(route) {
                                                        popUpTo(ROUTE_LOBBY) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        if (selected) icons.first else icons.second,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("nav_$route")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_LOBBY,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .let { if (!isMatchFullScreen) it.statusBarsPadding() else it }
                            ) {
                                composable(ROUTE_LOBBY) {
                                    LobbyScreen(
                                        me = profile,
                                        onlinePlayersState = onlinePlayersState,
                                        topPlayersState = topPlayersState,
                                        challengesState = challengesState,
                                        openChallengesState = openChallengesState,
                                        matchesState = matchesState,
                                        liveMatchesState = liveMatchesState,
                                        preferredTimeMinutes = prefTime,
                                        preferredCpuLevel = prefCpu,
                                        isBusy = isBusy,
                                        onToggleOnline = viewModel::toggleOnline,
                                        onCreateOpenChallenge = { timeMin, color ->
                                            viewModel.createOpenChallenge(profile, timeMin, color, isEn)
                                        },
                                        onJoinOpenChallenge = { challenge ->
                                            viewModel.joinOpenChallenge(challenge, profile, isEn) { matchId ->
                                                autoNavigatedMatchIds = autoNavigatedMatchIds + matchId
                                                navController.navigate("online_match/$matchId") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onSendChallenge = { opponent, timeMin, color ->
                                            viewModel.sendChallenge(profile, opponent, timeMin, color, isEn)
                                        },
                                        onAcceptChallenge = { challenge ->
                                            viewModel.acceptChallenge(challenge, isEn) { matchId ->
                                                autoNavigatedMatchIds = autoNavigatedMatchIds + matchId
                                                navController.navigate("online_match/$matchId") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onDeclineChallenge = viewModel::declineChallenge,
                                        onCancelChallenge = viewModel::cancelChallenge,
                                        onOpenMatch = { matchId ->
                                            navController.navigate("online_match/$matchId") {
                                                launchSingleTop = true
                                            }
                                        },
                                        onStartCpuMatch = { level, timeMin, color ->
                                            viewModel.updatePreferences(timeMin, level)
                                            val colorStr = color.toFirestoreString()
                                            navController.navigate("cpu_match/$level/$timeMin/$colorStr")
                                        }
                                    )
                                }

                                composable(ROUTE_RULES) {
                                    RulesScreen()
                                }

                                composable(ROUTE_PROFILE) {
                                    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
                                    ProfileScreen(
                                        me = profile,
                                        prefs = prefs,
                                        matches = matches,
                                        onUpdateProfile = { newName, newAvatar, newPhoto, clearPhoto ->
                                            viewModel.registerOrUpdateProfile(
                                                displayName = newName,
                                                avatarIndex = newAvatar,
                                                photoBase64 = newPhoto,
                                                clearPhoto = clearPhoto,
                                                languageCode = appLanguage.code
                                            )
                                        },
                                        onUploadPhoto = { b64, clearPhoto ->
                                            viewModel.updateProfilePhoto(b64, clearPhoto, isEn)
                                        },
                                        onLanguageChange = { lang ->
                                            onLanguageChanged(lang)
                                            viewModel.updateLanguage(lang.code)
                                        },
                                        onOpenMatchReview = { matchId ->
                                            navController.navigate("online_match/$matchId") {
                                                launchSingleTop = true
                                            }
                                        },
                                        onSignOutClick = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                beforeSignOut = { viewModel.goOfflineBeforeSignOut() }
                                            )
                                        }
                                    )
                                }

                                composable(
                                    route = ROUTE_ONLINE_MATCH,
                                    arguments = listOf(navArgument("matchId") { type = NavType.StringType })
                                ) { entry ->
                                    val matchId = entry.arguments?.getString("matchId").orEmpty()
                                    OnlineMatchScreen(
                                        matchId = matchId,
                                        me = profile,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = ROUTE_CPU_MATCH,
                                    arguments = listOf(
                                        navArgument("level") { type = NavType.IntType },
                                        navArgument("timeMin") { type = NavType.IntType },
                                        navArgument("color") { type = NavType.StringType }
                                    )
                                ) { entry ->
                                    val level = entry.arguments?.getInt("level") ?: 3
                                    val timeMin = entry.arguments?.getInt("timeMin") ?: 5
                                    val color = PieceColor.fromFirestoreString(entry.arguments?.getString("color"))
                                    CpuMatchScreen(
                                        initialLevel = level,
                                        initialTimeMinutes = timeMin,
                                        initialHumanColor = color,
                                        playerName = profile.displayName,
                                        playerAvatarIndex = profile.avatarIndex.toInt(),
                                        playerPhotoBase64 = profile.photoBase64,
                                        onMatchFinished = { didWin ->
                                            viewModel.recordCpuOutcome(didWin)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
