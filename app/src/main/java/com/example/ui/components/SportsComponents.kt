package com.example.ui.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.KitPattern
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.RatingBronze
import com.example.ui.theme.RatingElite
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RatingSilver
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.StadiumSurfaceElevated
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File

fun hexToColor(hex: String, fallback: Color = Color(0xFF10B981)): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
fun HeroBannerImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f,
    overlayContent: @Composable BoxScope.() -> Unit = {},
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(20.dp)),
    ) {
        AsyncImage(
            model = drawableRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to StadiumMidnight.copy(alpha = 0.35f),
                        1f to StadiumMidnight.copy(alpha = 0.94f),
                    ),
                ),
        )
        overlayContent()
    }
}

@Composable
fun ClubCrest(
    shortCode: String,
    primaryHex: String,
    secondaryHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    customCrestPath: String? = null,
) {
    val primary = remember(primaryHex) { hexToColor(primaryHex) }
    val secondary = remember(secondaryHex) { hexToColor(secondaryHex, Color.White) }
    val hasCustomFile = remember(customCrestPath) {
        customCrestPath != null && File(customCrestPath).exists()
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (hasCustomFile && customCrestPath != null) {
            AsyncImage(
                model = File(customCrestPath),
                contentDescription = "$shortCode crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, secondary.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.04f)
                    lineTo(w * 0.92f, h * 0.16f)
                    lineTo(w * 0.88f, h * 0.58f)
                    cubicTo(w * 0.84f, h * 0.82f, w * 0.64f, h * 0.92f, w * 0.5f, h * 0.97f)
                    cubicTo(w * 0.36f, h * 0.92f, w * 0.16f, h * 0.82f, w * 0.12f, h * 0.58f)
                    lineTo(w * 0.08f, h * 0.16f)
                    close()
                }
                drawPath(shield, color = primary)
                clipPath(shield) {
                    drawRect(
                        color = secondary.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.5f, 0f),
                        size = Size(w * 0.5f, h),
                    )
                    drawLine(
                        color = secondary.copy(alpha = 0.8f),
                        start = Offset(0f, h * 0.25f),
                        end = Offset(w, h * 0.25f),
                        strokeWidth = h * 0.07f,
                    )
                }
                drawPath(shield, color = Color(0xFFF5B700).copy(alpha = 0.9f), style = Stroke(width = w * 0.055f))
            }
            val textContrast = if ((primary.red * 0.299f + primary.green * 0.587f + primary.blue * 0.114f) > 0.62f) {
                Color(0xFF0A0F1A)
            } else {
                Color.White
            }
            Text(
                text = shortCode.take(3).uppercase(),
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.31f).sp,
                color = textContrast,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun KitShirtPreview(
    primaryHex: String,
    secondaryHex: String,
    pattern: KitPattern,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
) {
    val primary = remember(primaryHex) { hexToColor(primaryHex) }
    val secondary = remember(secondaryHex) { hexToColor(secondaryHex, Color.White) }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shirt = Path().apply {
            moveTo(w * 0.30f, h * 0.10f)
            lineTo(w * 0.08f, h * 0.24f)
            lineTo(w * 0.02f, h * 0.44f)
            lineTo(w * 0.20f, h * 0.49f)
            lineTo(w * 0.24f, h * 0.36f)
            lineTo(w * 0.24f, h * 0.92f)
            lineTo(w * 0.76f, h * 0.92f)
            lineTo(w * 0.76f, h * 0.36f)
            lineTo(w * 0.80f, h * 0.49f)
            lineTo(w * 0.98f, h * 0.44f)
            lineTo(w * 0.92f, h * 0.24f)
            lineTo(w * 0.70f, h * 0.10f)
            cubicTo(w * 0.62f, h * 0.19f, w * 0.38f, h * 0.19f, w * 0.30f, h * 0.10f)
            close()
        }
        drawPath(shirt, color = primary)
        clipPath(shirt) {
            when (pattern) {
                KitPattern.STRIPES -> {
                    for (i in 0 until 5) {
                        if (i % 2 == 1) {
                            drawRect(secondary, Offset(w * (0.20f + i * 0.12f), 0f), Size(w * 0.09f, h))
                        }
                    }
                }
                KitPattern.HOOPS -> {
                    for (i in 0 until 4) {
                        drawRect(secondary, Offset(0f, h * (0.26f + i * 0.18f)), Size(w, h * 0.09f))
                    }
                }
                KitPattern.SASH -> {
                    val sash = Path().apply {
                        moveTo(w * 0.15f, h * 0.95f)
                        lineTo(w * 0.32f, h * 0.95f)
                        lineTo(w * 0.85f, h * 0.08f)
                        lineTo(w * 0.68f, h * 0.08f)
                        close()
                    }
                    drawPath(sash, secondary)
                }
                KitPattern.HALF_HALF -> {
                    drawRect(secondary, Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
                }
                KitPattern.CHEVRON -> {
                    val chev = Path().apply {
                        moveTo(0f, h * 0.34f)
                        lineTo(w * 0.5f, h * 0.56f)
                        lineTo(w, h * 0.34f)
                        lineTo(w, h * 0.46f)
                        lineTo(w * 0.5f, h * 0.68f)
                        lineTo(0f, h * 0.46f)
                        close()
                    }
                    drawPath(chev, secondary)
                }
                KitPattern.SOLID -> {
                    drawRect(secondary, Offset(0f, h * 0.44f), Size(w * 0.22f, h * 0.05f))
                    drawRect(secondary, Offset(w * 0.78f, h * 0.44f), Size(w * 0.22f, h * 0.05f))
                }
            }
        }
        drawPath(shirt, color = Color.White.copy(alpha = 0.25f), style = Stroke(width = 2.5f))
    }
}

@Composable
fun RatingBadge(rating: Int, modifier: Modifier = Modifier) {
    val bg = when {
        rating >= 85 -> RatingElite
        rating >= 77 -> RatingGold
        rating >= 68 -> RatingSilver
        else -> RatingBronze
    }
    Surface(
        modifier = modifier,
        color = bg.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, bg.copy(alpha = 0.55f)),
    ) {
        Text(
            text = "$rating",
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = bg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun AttributeBar(label: String, value: Int, modifier: Modifier = Modifier) {
    val barColor = when {
        value >= 85 -> RatingElite
        value >= 75 -> RatingGold
        value >= 65 -> Color(0xFF38BDF8)
        else -> BroadcastMuted
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = BroadcastMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$value",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = barColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(StadiumSurfaceElevated),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun QrCodeCanvas(payload: String, modifier: Modifier = Modifier, size: Dp = 156.dp) {
    val bitmap = remember(payload) {
        runCatching {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 256, 256)
            val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
            for (x in 0 until 256) {
                for (y in 0 until 256) {
                    bmp.setPixel(
                        x,
                        y,
                        if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
                    )
                }
            }
            bmp
        }.getOrNull()
    }
    if (bitmap != null) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "LAN lobby join QR code",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .background(Color.White, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("QR UNAVAILABLE", color = Color.Black, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = BroadcastWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BroadcastMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

fun formatMoney(amount: Long): String {
    val absVal = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000L -> String.format("%s$%.1fM", sign, absVal / 1_000_000.0)
        absVal >= 1_000L -> String.format("%s$%dK", sign, absVal / 1_000L)
        else -> "$sign$$absVal"
    }
}
