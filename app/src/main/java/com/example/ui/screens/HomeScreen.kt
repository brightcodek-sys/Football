package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.SaveSlotEntity
import com.example.ui.components.ClubCrest
import com.example.ui.components.formatMoney
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumDeep
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.TrophyGold

/**
 * Football League 2027-inspired full-bleed night stadium broadcast hub.
 * Dramatic stadium photography runs edge-to-edge behind sleek frosted mode cards.
 */
@Composable
fun HomeScreen(
    activeSlot: SaveSlotEntity?,
    leagueCount: Int,
    nationCount: Int,
    clubCount: Int,
    onQuickKickoff: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenLan: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenDatabase: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_stadium_hero) else null

    Box(modifier = Modifier.fillMaxSize().background(StadiumDeep)) {
        // Full-bleed night stadium backdrop
        AsyncImage(
            model = R.drawable.img_stadium_hero,
            contentDescription = "Floodlit football stadium pitch at night",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Rich broadcast vignette overlay so floating glass cards pop crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to StadiumDeep.copy(alpha = 0.72f),
                        0.38f to StadiumMidnight.copy(alpha = 0.36f),
                        0.72f to StadiumMidnight.copy(alpha = 0.82f),
                        1f to StadiumDeep.copy(alpha = 0.96f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Broadcast Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "FOOTBALL LEAGUE",
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = BroadcastWhite,
                            letterSpacing = 1.4.sp,
                        )
                        Surface(
                            color = TrophyGold,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "2027",
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = StadiumDeep,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = PitchElectric, modifier = Modifier.size(12.dp))
                        Text(
                            text = "OFFLINE 60FPS  •  $leagueCount LEAGUES  •  $nationCount NATIONS",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = PitchElectric,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
                Surface(
                    color = StadiumDeep.copy(alpha = 0.65f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = BroadcastWhite)
                    }
                }
            }

            Spacer(Modifier.height(42.dp))

            // Center Headline + Primary Play CTA
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "APEX PITCH EDITION",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = TrophyGold,
                    letterSpacing = 1.8.sp,
                )
                Text(
                    text = "KICK OFF THE\nNEW SEASON.",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                    lineHeight = 42.sp,
                    color = BroadcastWhite,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onQuickKickoff,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("btn_quick_kickoff"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EXHIBITION", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 1.sp)
                    }
                    Surface(
                        onClick = onOpenTournaments,
                        color = TrophyGold.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, TrophyGold),
                        modifier = Modifier.testTag("btn_tournaments"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(20.dp))
                            Text("CUPS", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TrophyGold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Active Career Quick-Resume Strip
            if (activeSlot != null) {
                Surface(
                    onClick = onOpenCareer,
                    color = StadiumMidnight.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_career_resume_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ClubCrest(activeSlot.clubShortCode, activeSlot.primaryHex, activeSlot.secondaryHex, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("RESUME CAREER • S${activeSlot.season} WK ${activeSlot.week}", fontFamily = JetBrainsMono, fontSize = 9.sp, color = TrophyGold)
                            Text("${activeSlot.clubName} • ${formatMoney(activeSlot.budget)}", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite, maxLines = 1)
                        }
                        Text("PLAY →", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PitchElectric)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // FL27 Horizontal Glass Mode Carousel
            Text(
                text = "GAME MODES",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = BroadcastMuted,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassModeCard(
                    title = "TOURNAMENTS",
                    subtitle = "World Cup • CL • AFCON",
                    icon = Icons.Filled.EmojiEvents,
                    accent = TrophyGold,
                    testTag = "tile_tournaments",
                    onClick = onOpenTournaments,
                )
                GlassModeCard(
                    title = "CAREER MODE",
                    subtitle = "Club • Transfers • Cups",
                    icon = Icons.Filled.Workspaces,
                    accent = PitchElectric,
                    testTag = "tile_career_mode",
                    onClick = onOpenCareer,
                )
                GlassModeCard(
                    title = "LAN 1V1",
                    subtitle = "Hotspot / Wi-Fi • No Data",
                    icon = Icons.Filled.WifiTethering,
                    accent = BroadcastCyan,
                    testTag = "tile_lan_mode",
                    onClick = onOpenLan,
                )
                GlassModeCard(
                    title = "TRAINING",
                    subtitle = "Free Kicks • Pens • Run",
                    icon = Icons.Filled.FitnessCenter,
                    accent = Color(0xFF34D399),
                    testTag = "tile_training_mode",
                    onClick = onOpenTraining,
                )
                GlassModeCard(
                    title = "DATABASE",
                    subtitle = "$clubCount Clubs • $nationCount Nations",
                    icon = Icons.Filled.Public,
                    accent = Color(0xFFA78BFA),
                    testTag = "tile_database_mode",
                    onClick = onOpenDatabase,
                )
                GlassModeCard(
                    title = "MATCHDAY",
                    subtitle = "PvAI / AIvAI Broadcast",
                    icon = Icons.Filled.SportsSoccer,
                    accent = Color(0xFF38BDF8),
                    testTag = "tile_matchday",
                    onClick = onQuickKickoff,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GlassModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = StadiumMidnight.copy(alpha = 0.76f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .width(154.dp)
            .height(116.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent)))
                .padding(14.dp),
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp).align(Alignment.TopStart))
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(title, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BroadcastMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
