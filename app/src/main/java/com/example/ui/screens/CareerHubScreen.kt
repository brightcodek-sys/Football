package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.CupFixtureEntity
import com.example.data.db.FixtureEntity
import com.example.data.db.LedgerEntryEntity
import com.example.data.db.PlayerEntity
import com.example.data.db.SaveSlotEntity
import com.example.data.db.StandingEntity
import com.example.data.db.TeamEntity
import com.example.data.db.YouthProspectEntity
import com.example.data.model.Formation
import com.example.data.model.GameSettings
import com.example.data.model.KitPattern
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.ui.components.ClubCrest
import com.example.ui.components.HeroBannerImage
import com.example.ui.components.KitShirtPreview
import com.example.ui.components.RatingBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatMoney
import com.example.ui.components.hexToColor
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumDeep
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import com.example.ui.theme.TrophyGold

@Composable
fun CareerHubScreen(
    saveSlots: List<SaveSlotEntity>,
    activeSlot: SaveSlotEntity?,
    squad: List<PlayerEntity>,
    standings: List<StandingEntity>,
    fixtures: List<FixtureEntity>,
    cups: List<CupFixtureEntity>,
    prospects: List<YouthProspectEntity>,
    ledger: List<LedgerEntryEntity>,
    transferTargets: List<PlayerEntity>,
    nations: List<TeamEntity>,
    settings: GameSettings,
    onBack: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onCreateCareer: (String, String, String, String, String, KitPattern, Uri?, Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onPlayMatch: (MatchConfig) -> Unit,
    onSimWeek: () -> Unit,
    onAdvanceSeason: () -> Unit,
    onRefreshMarket: (Int, Int) -> Unit,
    onBuyPlayer: (PlayerEntity) -> Unit,
    onSellPlayer: (PlayerEntity) -> Unit,
    onPromoteProspect: (YouthProspectEntity) -> Unit,
    onUpgradeFacility: (String) -> Unit,
    onToggleStarter: (PlayerEntity) -> Unit,
    onSetFormation: (Formation) -> Unit,
    onAcceptIntlOffer: (String) -> Unit,
    onUpdateClubBranding: (String, String, String, String, KitPattern, String, Uri?, Uri?) -> Unit,
) {
    BackHandler(onBack = onBack)

    var showCreateFlow by remember { mutableStateOf(activeSlot == null && saveSlots.isEmpty()) }
    var currentTab by remember { mutableIntStateOf(0) } // 0=Home,1=Squad,2=Market,3=Tables,4=Club

    if (showCreateFlow || activeSlot == null) {
        CreateCareerView(
            saveSlots = saveSlots,
            onBack = {
                if (activeSlot != null) showCreateFlow = false else onBack()
            },
            onSelectExisting = { id ->
                onSelectSlot(id)
                showCreateFlow = false
            },
            onDeleteSlot = onDeleteSlot,
            onCreate = { name, code, pHex, sHex, stadium, pat, uri, tier ->
                onCreateCareer(name, code, pHex, sHex, stadium, pat, uri, tier)
                showCreateFlow = false
            },
        )
        return
    }

    val nextLeagueFixture = remember(fixtures, activeSlot) {
        fixtures.firstOrNull {
            !it.played && (it.homeTeamId == activeSlot.clubId || it.awayTeamId == activeSlot.clubId)
        }
    }
    val nextCupFixture = remember(cups, activeSlot) {
        cups.firstOrNull {
            !it.played && (it.homeTeamId == activeSlot.clubId || it.awayTeamId == activeSlot.clubId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Career Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            ClubCrest(activeSlot.clubShortCode, activeSlot.primaryHex, activeSlot.secondaryHex, size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(activeSlot.clubName, style = MaterialTheme.typography.titleLarge, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("S${activeSlot.season} • Wk ${activeSlot.week}/10 • Div ${activeSlot.divisionTier} • ${formatMoney(activeSlot.budget)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = TrophyGold)
            }
            IconButton(onClick = { showCreateFlow = true }, modifier = Modifier.testTag("career_slots_btn")) {
                Icon(Icons.Filled.Add, contentDescription = "Switch or create save slot", tint = BroadcastWhite)
            }
        }

        // Content Tab
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentTab) {
                0 -> CareerDashboardTab(
                    slot = activeSlot,
                    nextFixture = nextLeagueFixture,
                    nextCup = nextCupFixture,
                    nations = nations,
                    onPlayLeague = { fix ->
                        onPlayMatch(
                            MatchConfig(
                                mode = MatchMode.CAREER_LEAGUE,
                                homeTeamId = fix.homeTeamId,
                                awayTeamId = fix.awayTeamId,
                                stadiumName = activeSlot.stadiumName,
                                weather = settings.defaultWeather,
                                cameraAngle = settings.defaultCamera,
                                difficulty = settings.defaultDifficulty,
                                durationMinutes = settings.defaultDurationMinutes,
                                fixtureId = fix.id,
                            ),
                        )
                    },
                    onPlayCup = { cup ->
                        onPlayMatch(
                            MatchConfig(
                                mode = MatchMode.CAREER_CUP,
                                homeTeamId = cup.homeTeamId,
                                awayTeamId = cup.awayTeamId,
                                stadiumName = activeSlot.stadiumName,
                                weather = settings.defaultWeather,
                                cameraAngle = settings.defaultCamera,
                                difficulty = settings.defaultDifficulty,
                                durationMinutes = settings.defaultDurationMinutes,
                                cupFixtureId = cup.id,
                            ),
                        )
                    },
                    onSimWeek = onSimWeek,
                    onAdvanceSeason = onAdvanceSeason,
                    onAcceptIntl = onAcceptIntlOffer,
                    onPlayIntl = { natId ->
                        val opp = nations.firstOrNull { it.id != natId }?.id ?: "nat_bra"
                        onPlayMatch(
                            MatchConfig(
                                mode = MatchMode.CAREER_INTERNATIONAL,
                                homeTeamId = natId,
                                awayTeamId = opp,
                                stadiumName = "World Cup Sovereign Stadium",
                                weather = settings.defaultWeather,
                                cameraAngle = settings.defaultCamera,
                                difficulty = settings.defaultDifficulty,
                                durationMinutes = settings.defaultDurationMinutes,
                            ),
                        )
                    },
                )
                1 -> CareerSquadTab(
                    slot = activeSlot,
                    squad = squad,
                    onToggleStarter = onToggleStarter,
                    onSetFormation = onSetFormation,
                    onSell = onSellPlayer,
                )
                2 -> CareerMarketTab(
                    budget = activeSlot.budget,
                    transferTargets = transferTargets,
                    prospects = prospects,
                    onRefreshMarket = onRefreshMarket,
                    onBuy = onBuyPlayer,
                    onPromote = onPromoteProspect,
                )
                3 -> CareerTablesTab(
                    clubId = activeSlot.clubId,
                    standings = standings,
                    cups = cups,
                )
                4 -> CareerClubTab(
                    slot = activeSlot,
                    ledger = ledger,
                    onUpgrade = onUpgradeFacility,
                    onSaveBranding = onUpdateClubBranding,
                )
            }
        }

        // Bottom Navigation Bar
        NavigationBar(containerColor = StadiumDeep) {
            NavigationBarItem(
                selected = currentTab == 0,
                onClick = { currentTab = 0 },
                icon = { Icon(Icons.Filled.Home, contentDescription = "Hub") },
                label = { Text("Hub") },
            )
            NavigationBarItem(
                selected = currentTab == 1,
                onClick = { currentTab = 1 },
                icon = { Icon(Icons.Filled.Groups, contentDescription = "Squad") },
                label = { Text("Squad") },
            )
            NavigationBarItem(
                selected = currentTab == 2,
                onClick = {
                    currentTab = 2
                    if (transferTargets.isEmpty()) onRefreshMarket(60, 92)
                },
                icon = { Icon(Icons.Filled.Storefront, contentDescription = "Market") },
                label = { Text("Market") },
            )
            NavigationBarItem(
                selected = currentTab == 3,
                onClick = { currentTab = 3 },
                icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = "Tables") },
                label = { Text("Tables") },
            )
            NavigationBarItem(
                selected = currentTab == 4,
                onClick = { currentTab = 4 },
                icon = { Icon(Icons.Filled.Apartment, contentDescription = "Club") },
                label = { Text("Club") },
            )
        }
    }
}

@Composable
private fun CreateCareerView(
    saveSlots: List<SaveSlotEntity>,
    onBack: () -> Unit,
    onSelectExisting: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onCreate: (String, String, String, String, String, KitPattern, Uri?, Int) -> Unit,
) {
    var clubName by remember { mutableStateOf("Sovereign United") }
    var shortCode by remember { mutableStateOf("SOV") }
    var stadium by remember { mutableStateOf("Crown Emerald Park") }
    var primaryHex by remember { mutableStateOf("#10B981") }
    var secondaryHex by remember { mutableStateOf("#FFFFFF") }
    var pattern by remember { mutableStateOf(KitPattern.STRIPES) }
    var tier by remember { mutableIntStateOf(3) }
    var crestUri by remember { mutableStateOf<Uri?>(null) }

    val crestPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) crestUri = uri
    }

    val colorSwatches = listOf("#10B981", "#1D4ED8", "#DC2626", "#F5B700", "#111827", "#7C3AED", "#EC4899")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text("CAREER SAVE SLOTS & NEW CLUB", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (saveSlots.isNotEmpty()) {
                item { SectionHeader("Saved Careers (${saveSlots.size}/5)") }
                items(saveSlots, key = { it.slotId }) { s ->
                    Surface(
                        onClick = { onSelectExisting(s.slotId) },
                        color = StadiumSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StadiumBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ClubCrest(s.clubShortCode, s.primaryHex, s.secondaryHex, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.clubName, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                Text("S${s.season} • Wk ${s.week} • Div ${s.divisionTier} • ${formatMoney(s.budget)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            }
                            IconButton(onClick = { onDeleteSlot(s.slotId) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete slot", tint = AlertCrimson)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader("Found Custom Club", "Offline local SQLite save • Zero pay-to-win")
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, StadiumBorder),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ClubCrest(shortCode, primaryHex, secondaryHex, size = 62.dp)
                            KitShirtPreview(primaryHex, secondaryHex, pattern, size = 76.dp)
                        }
                        OutlinedButton(
                            onClick = { crestPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (crestUri != null) "Custom PNG Crest Selected ✓" else "Import PNG Crest (Photo Picker)")
                        }
                        OutlinedTextField(value = clubName, onValueChange = { clubName = it }, label = { Text("Club Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("input_club_name"))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = shortCode, onValueChange = { shortCode = it.take(3).uppercase() }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.35f))
                            OutlinedTextField(value = stadium, onValueChange = { stadium = it }, label = { Text("Stadium Name") }, singleLine = true, modifier = Modifier.weight(0.65f))
                        }
                        Text("Primary Kit Color", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            colorSwatches.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .background(hexToColor(hex), CircleShape)
                                        .clickable { primaryHex = hex },
                                )
                            }
                        }
                        Text("Kit Pattern", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KitPattern.entries.forEach { kp ->
                                FilterChip(selected = pattern == kp, onClick = { pattern = kp }, label = { Text(kp.label) })
                            }
                        }
                        Text("Starting Division Tier", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3 to "Div 3 (Underdog)", 2 to "Div 2 (Challenger)", 1 to "Div 1 (Elite)").forEach { (t, lbl) ->
                                FilterChip(selected = tier == t, onClick = { tier = t }, label = { Text(lbl) })
                            }
                        }
                        Button(
                            onClick = { onCreate(clubName, shortCode, primaryHex, secondaryHex, stadium, pattern, crestUri, tier) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_create_career"),
                        ) {
                            Text("CREATE CLUB & START CAREER", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerDashboardTab(
    slot: SaveSlotEntity,
    nextFixture: FixtureEntity?,
    nextCup: CupFixtureEntity?,
    nations: List<TeamEntity>,
    onPlayLeague: (FixtureEntity) -> Unit,
    onPlayCup: (CupFixtureEntity) -> Unit,
    onSimWeek: () -> Unit,
    onAdvanceSeason: () -> Unit,
    onAcceptIntl: (String) -> Unit,
    onPlayIntl: (String) -> Unit,
) {
    val offeredNation = remember(slot.internationalOfferTeamId, nations) {
        nations.firstOrNull { it.id == slot.internationalOfferTeamId }
    }
    val managedNation = remember(slot.internationalTeamId, nations) {
        nations.firstOrNull { it.id == slot.internationalTeamId }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroBannerImage(
                drawableRes = R.drawable.img_career_banner,
                contentDescription = "Stadium player tunnel",
                aspectRatio = 16f / 7.5f,
            ) {
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text("SEASON ${slot.season}  •  DIVISION ${slot.divisionTier}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = TrophyGold)
                    Text(slot.stadiumName.uppercase(), style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
                    Text("Trophies: ${slot.trophiesWon}  •  Stadium Lv.${slot.stadiumLevel}  •  Training Lv.${slot.trainingLevel}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                }
            }
        }

        // Next League Fixture or Season Complete
        item {
            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (nextFixture != null) {
                        Text("NEXT LEAGUE MATCH • WEEK ${nextFixture.week}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = PitchElectric)
                        Text("${nextFixture.homeTeamName}  vs  ${nextFixture.awayTeamName}", style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayLeague(nextFixture) },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_play_career_fixture"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("PLAY MATCH", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                            OutlinedButton(
                                onClick = onSimWeek,
                                modifier = Modifier.height(48.dp).testTag("btn_sim_week"),
                            ) {
                                Text("SIM", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    } else {
                        Text("SEASON COMPLETE!", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = TrophyGold)
                        Text("Ready for Promotion / Relegation, Prize Money & Player Age Growth?", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Button(
                            onClick = onAdvanceSeason,
                            colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = StadiumDeep),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text("START SEASON ${slot.season + 1}", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        // Next Cup Fixture
        if (nextCup != null) {
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${nextCup.competitionName.uppercase()} • ${nextCup.roundName}", fontFamily = JetBrainsMono, fontSize = 9.sp, color = TrophyGold)
                            Text("${nextCup.homeTeamName} vs ${nextCup.awayTeamName}", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                        }
                        Button(
                            onClick = { onPlayCup(nextCup) },
                            colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = StadiumDeep),
                        ) {
                            Text("PLAY CUP", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // International Management Offer / Active Role
        if (managedNation != null) {
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = BroadcastCyan)
                            Column {
                                Text("NATIONAL TEAM MANAGER", fontFamily = JetBrainsMono, fontSize = 9.sp, color = BroadcastCyan)
                                Text(managedNation.name, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                            }
                        }
                        OutlinedButton(onClick = { onPlayIntl(managedNation.id) }) { Text("QUALIFIER") }
                    }
                }
            }
        } else if (offeredNation != null) {
            item {
                Surface(
                    color = StadiumSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BroadcastCyan),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("INTERNATIONAL OFFER RECEIVED", fontFamily = JetBrainsMono, fontSize = 9.sp, color = BroadcastCyan)
                            Text("Manage ${offeredNation.name} (${offeredNation.overallRating} OVR)", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                        }
                        Button(onClick = { onAcceptIntl(offeredNation.id) }) { Text("ACCEPT") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerSquadTab(
    slot: SaveSlotEntity,
    squad: List<PlayerEntity>,
    onToggleStarter: (PlayerEntity) -> Unit,
    onSetFormation: (Formation) -> Unit,
    onSell: (PlayerEntity) -> Unit,
) {
    val activeFormation = remember(slot.formation) {
        runCatching { Formation.valueOf(slot.formation) }.getOrDefault(Formation.F_4_3_3)
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            SectionHeader("Formation Tactics")
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Formation.entries.forEach { f ->
                    FilterChip(selected = activeFormation == f, onClick = { onSetFormation(f) }, label = { Text(f.label) })
                }
            }
            Spacer(Modifier.height(10.dp))
            SectionHeader("Squad (${squad.size})", "Tap XI/BN to toggle starter")
        }
        items(squad, key = { it.id }) { p ->
            Surface(
                color = if (p.isStarting) StadiumSurface else StadiumSurface.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (p.isStarting) PitchEmerald.copy(alpha = 0.5f) else StadiumBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = { onToggleStarter(p) },
                        color = if (p.isStarting) PitchEmerald.copy(alpha = 0.2f) else StadiumSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (p.isStarting) "XI" else "BN",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (p.isStarting) PitchElectric else BroadcastMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${p.position} • Age ${p.age} • Fit ${p.fitness}% • ${formatMoney(p.marketValue)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                    }
                    RatingBadge(p.overall)
                    OutlinedButton(onClick = { onSell(p) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("SELL", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerMarketTab(
    budget: Long,
    transferTargets: List<PlayerEntity>,
    prospects: List<YouthProspectEntity>,
    onRefreshMarket: (Int, Int) -> Unit,
    onBuy: (PlayerEntity) -> Unit,
    onPromote: (YouthProspectEntity) -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0=Transfers, 1=Youth Academy
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Transfer Market") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Youth Academy (${prospects.size})") })
                Spacer(Modifier.weight(1f))
                Text(formatMoney(budget), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TrophyGold)
            }
        }
        if (mode == 0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = false, onClick = { onRefreshMarket(60, 74) }, label = { Text("60-74") })
                    FilterChip(selected = false, onClick = { onRefreshMarket(75, 84) }, label = { Text("75-84") })
                    FilterChip(selected = false, onClick = { onRefreshMarket(85, 95) }, label = { Text("85+ Stars") })
                }
            }
            items(transferTargets, key = { it.id }) { p ->
                Surface(color = StadiumSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RatingBadge(p.overall)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1)
                            Text("${p.position} • Age ${p.age} • POT ${p.potential} • ${formatMoney(p.marketValue)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                        }
                        Button(
                            onClick = { onBuy(p) },
                            enabled = budget >= p.marketValue,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) { Text("SIGN", fontSize = 12.sp) }
                    }
                }
            }
        } else {
            items(prospects, key = { it.id }) { yp ->
                Surface(color = StadiumSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.4f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RatingBadge(yp.currentOverall)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(yp.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                            Text("${yp.position} • Age ${yp.age} • POT ${yp.potential} • Fee ${formatMoney(yp.scoutCost)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastCyan)
                        }
                        Button(onClick = { onPromote(yp) }, enabled = budget >= yp.scoutCost) { Text("PROMOTE") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerTablesTab(
    clubId: String,
    standings: List<StandingEntity>,
    cups: List<CupFixtureEntity>,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SectionHeader("Division Standings", "Top 2 promoted • Bottom relegated") }
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("#", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted, modifier = Modifier.width(24.dp))
                Text("CLUB", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted, modifier = Modifier.weight(1f))
                Text("P", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted, modifier = Modifier.width(26.dp))
                Text("W", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted, modifier = Modifier.width(26.dp))
                Text("GD", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted, modifier = Modifier.width(34.dp))
                Text("PTS", fontFamily = JetBrainsMono, fontSize = 10.sp, color = TrophyGold, modifier = Modifier.width(34.dp))
            }
        }
        items(standings.size) { idx ->
            val row = standings[idx]
            val isMine = row.teamId == clubId
            Surface(
                color = if (isMine) PitchEmerald.copy(alpha = 0.16f) else StadiumSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isMine) PitchEmerald else StadiumBorder),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${idx + 1}",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = if (idx < 2) PitchElectric else BroadcastMuted,
                        modifier = Modifier.width(24.dp),
                    )
                    Text(row.teamName, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${row.played}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastMuted, modifier = Modifier.width(26.dp))
                    Text("${row.won}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastMuted, modifier = Modifier.width(26.dp))
                    Text("${row.goalsFor - row.goalsAgainst}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastWhite, modifier = Modifier.width(34.dp))
                    Text("${row.points}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TrophyGold, modifier = Modifier.width(34.dp))
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            SectionHeader("Domestic & Continental Cups")
        }
        items(cups, key = { it.id }) { cup ->
            Surface(color = StadiumSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.35f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cup.competitionName} • ${cup.roundName}", fontFamily = JetBrainsMono, fontSize = 9.sp, color = TrophyGold)
                        Text("${cup.homeTeamName} vs ${cup.awayTeamName}", style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                    }
                    Text(
                        if (cup.played) "${cup.homeScore}-${cup.awayScore}" else "LIVE",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = if (cup.played) BroadcastMuted else PitchElectric,
                    )
                }
            }
        }
    }
}

@Composable
private fun CareerClubTab(
    slot: SaveSlotEntity,
    ledger: List<LedgerEntryEntity>,
    onUpgrade: (String) -> Unit,
    onSaveBranding: (String, String, String, String, KitPattern, String, Uri?, Uri?) -> Unit,
) {
    var clubName by remember(slot.clubName) { mutableStateOf(slot.clubName) }
    var shortCode by remember(slot.clubShortCode) { mutableStateOf(slot.clubShortCode) }
    var stadiumName by remember(slot.stadiumName) { mutableStateOf(slot.stadiumName) }
    var primaryHex by remember(slot.primaryHex) { mutableStateOf(slot.primaryHex) }
    var pattern by remember { mutableStateOf(KitPattern.STRIPES) }
    var crestUri by remember { mutableStateOf<Uri?>(null) }
    var kitUri by remember { mutableStateOf<Uri?>(null) }

    val crestPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) crestUri = it }
    val kitPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) kitUri = it }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader("Stadium & Facilities", "Budget: ${formatMoney(slot.budget)}") }
        val facilities = listOf(
            Triple("STADIUM", "Stadium Capacity", slot.stadiumLevel),
            Triple("TRAINING", "Training Complex", slot.trainingLevel),
            Triple("MEDICAL", "Medical Center", slot.medicalLevel),
            Triple("COMMERCIAL", "Commercial HQ", slot.commercialLevel),
        )
        items(facilities) { (key, title, lvl) ->
            val cost = lvl * 2_200_000L
            Surface(color = StadiumSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                        Text("Level $lvl / 5  •  Upgrade ${formatMoney(cost)}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                    }
                    Button(
                        onClick = { onUpgrade(key) },
                        enabled = lvl < 5 && slot.budget >= cost,
                        colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = StadiumDeep),
                    ) { Text(if (lvl >= 5) "MAX" else "UPGRADE") }
                }
            }
        }

        item {
            SectionHeader("Club Identity & Kit Studio", "Import custom PNG crest or kit texture")
            Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ClubCrest(shortCode, primaryHex, slot.secondaryHex, size = 54.dp)
                        KitShirtPreview(primaryHex, slot.secondaryHex, pattern, size = 66.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = clubName, onValueChange = { clubName = it }, label = { Text("Club Name") }, singleLine = true, modifier = Modifier.weight(0.68f))
                        OutlinedTextField(value = shortCode, onValueChange = { shortCode = it.take(3).uppercase() }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.32f))
                    }
                    OutlinedTextField(value = stadiumName, onValueChange = { stadiumName = it }, label = { Text("Stadium") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Primary Kit Color", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("#10B981", "#1D4ED8", "#DC2626", "#F5B700", "#111827", "#7C3AED", "#EC4899").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .background(hexToColor(hex), CircleShape)
                                    .clickable { primaryHex = hex },
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KitPattern.entries.forEach { kp ->
                            FilterChip(selected = pattern == kp, onClick = { pattern = kp }, label = { Text(kp.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { crestPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                            Text(if (crestUri != null) "Crest ✓" else "PNG Crest")
                        }
                        OutlinedButton(onClick = { kitPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                            Text(if (kitUri != null) "Kit ✓" else "PNG Kit")
                        }
                    }
                    Button(
                        onClick = { onSaveBranding(clubName, shortCode, primaryHex, slot.secondaryHex, pattern, stadiumName, crestUri, kitUri) },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("SAVE CLUB BRANDING") }
                }
            }
        }

        item { SectionHeader("Financial Ledger") }
        items(ledger.take(12), key = { it.id }) { e ->
            Row(modifier = Modifier.fillMaxWidth().background(StadiumSurface, RoundedCornerShape(10.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(e.description, style = MaterialTheme.typography.bodySmall, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("S${e.season} Wk ${e.week} • ${e.category}", fontFamily = JetBrainsMono, fontSize = 9.sp, color = BroadcastMuted)
                }
                Text(
                    (if (e.amount >= 0) "+" else "") + formatMoney(e.amount),
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (e.amount >= 0) PitchElectric else AlertCrimson,
                )
            }
        }
    }
}
