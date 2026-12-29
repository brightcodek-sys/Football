package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.TrainingDrill
import com.example.ui.components.HeroBannerImage
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TrophyGold

@Composable
fun TrainingScreen(
    onBack: () -> Unit,
    onStartDrill: (TrainingDrill) -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text("TRAINING GROUND", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HeroBannerImage(
                    drawableRes = R.drawable.img_training_ground,
                    contentDescription = "Morning training pitch with free kick mannequins",
                    aspectRatio = 16f / 8f,
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("PRACTICE PITCH", fontFamily = JetBrainsMono, fontSize = 10.sp, color = PitchElectric, letterSpacing = 1.sp)
                        Text("MASTER SET PIECES & CLOSE CONTROL", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
                    }
                }
            }

            items(TrainingDrill.entries) { drill ->
                val (icon, accent) = when (drill) {
                    TrainingDrill.FREE_KICKS -> Icons.Filled.GpsFixed to TrophyGold
                    TrainingDrill.PENALTIES -> Icons.Filled.SportsSoccer to PitchElectric
                    TrainingDrill.CORNERS -> Icons.Filled.Flag to BroadcastCyan
                    TrainingDrill.DRIBBLING -> Icons.Filled.DirectionsRun to PitchEmerald
                }
                Surface(
                    onClick = { onStartDrill(drill) },
                    color = StadiumSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, StadiumBorder),
                    modifier = Modifier.fillMaxWidth().testTag("drill_${drill.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(12.dp).size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(drill.title.uppercase(), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = BroadcastWhite)
                            Text(drill.description, style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Start drill", tint = accent, modifier = Modifier.size(26.dp))
                    }
                }
            }
            item { Spacer(Modifier.size(8.dp)) }
        }
    }
}
