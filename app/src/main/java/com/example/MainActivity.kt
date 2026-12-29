package com.example

import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CareerHubScreen
import com.example.ui.screens.DatabaseScreen
import com.example.ui.screens.FriendlySetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanLobbyScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TournamentScreen
import com.example.ui.screens.TrainingScreen
import com.example.ui.theme.ApexPitchTheme
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.StadiumMidnight
import com.example.viewmodel.AppViewModel
import kotlin.math.abs
import kotlin.math.hypot

object Routes {
    const val HOME = "home"
    const val FRIENDLY = "friendly_setup"
    const val TOURNAMENTS = "tournaments"
    const val MATCH = "live_match"
    const val CAREER = "career_hub"
    const val LAN = "lan_lobby"
    const val TRAINING = "training"
    const val DATABASE = "world_database"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ApexPitchTheme {
                val isBootstrapping by viewModel.isBootstrapping.collectAsState()
                val leagues by viewModel.leagues.collectAsState()
                val clubs by viewModel.clubs.collectAsState()
                val nations by viewModel.nationalTeams.collectAsState()
                val customTeams by viewModel.customTeams.collectAsState()
                val saveSlots by viewModel.saveSlots.collectAsState()
                val activeSlot by viewModel.activeSlot.collectAsState()
                val activeSquad by viewModel.activeClubSquad.collectAsState()
                val standings by viewModel.careerStandings.collectAsState()
                val fixtures by viewModel.careerFixtures.collectAsState()
                val cups by viewModel.careerCups.collectAsState()
                val prospects by viewModel.careerProspects.collectAsState()
                val ledger by viewModel.careerLedger.collectAsState()
                val transferTargets by viewModel.transferTargets.collectAsState()
                val inspectedSquad by viewModel.inspectedSquad.collectAsState()
                val optionFileStatus by viewModel.optionFileStatus.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val activeEngine by viewModel.activeMatchEngine.collectAsState()
                val statusToast by viewModel.statusToast.collectAsState()

                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(statusToast) {
                    val msg = statusToast ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }

                Box(modifier = Modifier.fillMaxSize().background(StadiumMidnight)) {
                    if (isBootstrapping) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "APEX PITCH",
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp,
                                color = BroadcastWhite,
                                letterSpacing = 2.sp,
                            )
                            Text(
                                text = "LOADING 16 LEAGUES & 211 FIFA NATIONS...",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = PitchElectric,
                            )
                            Spacer(Modifier.height(22.dp))
                            CircularProgressIndicator(color = PitchElectric)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "100% Offline SQLite Setup",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastMuted,
                            )
                        }
                    } else {
                        val navController = rememberNavController()
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    activeSlot = activeSlot,
                                    leagueCount = leagues.size,
                                    nationCount = nations.size,
                                    clubCount = clubs.size,
                                    onQuickKickoff = { navController.navigate(Routes.FRIENDLY) },
                                    onOpenTournaments = { navController.navigate(Routes.TOURNAMENTS) },
                                    onOpenCareer = { navController.navigate(Routes.CAREER) },
                                    onOpenLan = { navController.navigate(Routes.LAN) },
                                    onOpenTraining = { navController.navigate(Routes.TRAINING) },
                                    onOpenDatabase = { navController.navigate(Routes.DATABASE) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                )
                            }
                            composable(Routes.TOURNAMENTS) {
                                TournamentScreen(
                                    clubs = clubs,
                                    nations = nations,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onPlayMatch = { cfg ->
                                        viewModel.launchMatch(cfg) {
                                            navController.navigate(Routes.MATCH)
                                        }
                                    },
                                )
                            }
                            composable(Routes.FRIENDLY) {
                                FriendlySetupScreen(
                                    clubs = clubs,
                                    nations = nations,
                                    customTeams = customTeams,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onKickoff = { cfg ->
                                        viewModel.launchMatch(cfg) {
                                            navController.navigate(Routes.MATCH)
                                        }
                                    },
                                )
                            }
                            composable(Routes.MATCH) {
                                val engine = activeEngine
                                if (engine != null) {
                                    MatchScreen(
                                        engine = engine,
                                        showRadar = settings.showRadar,
                                        onExitMatch = {
                                            viewModel.closeMatchWithoutSaving()
                                            navController.popBackStack()
                                        },
                                        onFinishMatch = { summary ->
                                            viewModel.finishMatch(summary) {
                                                navController.popBackStack()
                                            }
                                        },
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }
                            composable(Routes.CAREER) {
                                CareerHubScreen(
                                    saveSlots = saveSlots,
                                    activeSlot = activeSlot,
                                    squad = activeSquad,
                                    standings = standings,
                                    fixtures = fixtures,
                                    cups = cups,
                                    prospects = prospects,
                                    ledger = ledger,
                                    transferTargets = transferTargets,
                                    nations = nations,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onSelectSlot = { viewModel.selectCareerSlot(it) },
                                    onCreateCareer = { name, code, pHex, sHex, stad, pat, uri, tier ->
                                        viewModel.createCareer(name, code, pHex, sHex, stad, pat, uri, tier) {}
                                    },
                                    onDeleteSlot = { viewModel.deleteCareerSlot(it) },
                                    onPlayMatch = { cfg ->
                                        viewModel.launchMatch(cfg) {
                                            navController.navigate(Routes.MATCH)
                                        }
                                    },
                                    onSimWeek = { viewModel.simNextWeek() },
                                    onAdvanceSeason = { viewModel.advanceSeason() },
                                    onRefreshMarket = { min, max -> viewModel.refreshTransferMarket(min, max) },
                                    onBuyPlayer = { viewModel.buyPlayer(it) },
                                    onSellPlayer = { viewModel.sellPlayer(it) },
                                    onPromoteProspect = { viewModel.promoteProspect(it) },
                                    onUpgradeFacility = { viewModel.upgradeFacility(it) },
                                    onToggleStarter = { viewModel.toggleStarter(it) },
                                    onSetFormation = { viewModel.setFormation(it) },
                                    onAcceptIntlOffer = { viewModel.acceptInternationalOffer(it) },
                                    onUpdateClubBranding = { name, code, pHex, sHex, pat, stad, cUri, kUri ->
                                        viewModel.updateClubBranding(name, code, pHex, sHex, pat, stad, cUri, kUri)
                                    },
                                )
                            }
                            composable(Routes.LAN) {
                                LanLobbyScreen(
                                    lanManager = viewModel.lanManager,
                                    clubs = clubs,
                                    nations = nations,
                                    customTeams = customTeams,
                                    onBack = { navController.popBackStack() },
                                    onLaunchLanMatch = { cfg ->
                                        viewModel.launchMatch(cfg) {
                                            navController.navigate(Routes.MATCH)
                                        }
                                    },
                                )
                            }
                            composable(Routes.TRAINING) {
                                TrainingScreen(
                                    onBack = { navController.popBackStack() },
                                    onStartDrill = { drill ->
                                        viewModel.launchTraining(drill) {
                                            navController.navigate(Routes.MATCH)
                                        }
                                    },
                                )
                            }
                            composable(Routes.DATABASE) {
                                DatabaseScreen(
                                    leagues = leagues,
                                    clubs = clubs,
                                    nations = nations,
                                    inspectedSquad = inspectedSquad,
                                    optionFileStatus = optionFileStatus,
                                    onBack = { navController.popBackStack() },
                                    onInspectTeam = { viewModel.inspectTeamSquad(it) },
                                    onExportJson = { viewModel.exportOptionFile(it) },
                                    onImportOptionFile = { viewModel.importOptionFile(it) },
                                )
                            }
                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onUpdateSettings = { viewModel.updateSettings(it) },
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp),
                    )
                }
            }
        }
    }

    /**
     * Bluetooth / Hardware Gamepad Support (Left Stick, D-Pad, A/B/X/Y, Start).
     */
    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val engine = viewModel.activeMatchEngine.value
        if (engine != null && (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
            val rawX = event.getAxisValue(MotionEvent.AXIS_X)
            val rawY = event.getAxisValue(MotionEvent.AXIS_Y)
            val x = if (abs(rawX) > 0.14f) rawX else 0f
            val y = if (abs(rawY) > 0.14f) rawY else 0f
            val sprint = hypot(x, y) > 0.78f || event.getAxisValue(MotionEvent.AXIS_RTRIGGER) > 0.35f
            engine.updateJoystick(x, y, sprint)
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val engine = viewModel.activeMatchEngine.value ?: return super.onKeyDown(keyCode, event)
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> {
                if (event.repeatCount == 0) engine.setShootHeld(true)
                true
            }
            KeyEvent.KEYCODE_BUTTON_B -> {
                if (event.repeatCount == 0) engine.triggerPassOrSwitch()
                true
            }
            KeyEvent.KEYCODE_BUTTON_X -> {
                if (event.repeatCount == 0) engine.triggerLobOrPress()
                true
            }
            KeyEvent.KEYCODE_BUTTON_Y -> {
                if (event.repeatCount == 0) engine.triggerSkillMove()
                true
            }
            KeyEvent.KEYCODE_BUTTON_START -> {
                if (event.repeatCount == 0) engine.togglePause()
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> { engine.updateJoystick(0f, -1f, false); true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { engine.updateJoystick(0f, 1f, false); true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { engine.updateJoystick(-1f, 0f, false); true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { engine.updateJoystick(1f, 0f, false); true }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val engine = viewModel.activeMatchEngine.value ?: return super.onKeyUp(keyCode, event)
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> { engine.setShootHeld(false); true }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                engine.updateJoystick(0f, 0f, false); true
            }
            else -> super.onKeyUp(keyCode, event)
        }
    }
}
