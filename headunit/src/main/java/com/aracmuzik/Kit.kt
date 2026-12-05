package com.aracmuzik

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

/** Theme choice: 0 = automatic (follows the system's day/night mode), 1 = light, 2 = dark. */
object Theme {
    var mode by mutableIntStateOf(0)
    private var prefs: SharedPreferences? = null

    fun init(ctx: Context) {
        val p = ctx.applicationContext.getSharedPreferences("theme", Context.MODE_PRIVATE)
        prefs = p
        mode = p.getInt("mode", 2)
    }

    fun set(value: Int) {
        mode = value
        prefs?.edit()?.putInt("mode", value)?.apply()
    }
}

/** The colours: an Apple-style scheme, dark or light, with one red accent. */
object C {
    /** What the system's night mode says right now (set by the activity). */
    var system by mutableStateOf(true)
    val dark: Boolean get() = when (Theme.mode) { 1 -> false; 2 -> true; else -> system }

    val Bg: Color get() = if (dark) Color(0xFF060D1C) else Color(0xFFF2F2F7)
    val Card: Color get() = if (dark) Color(0xFF101C32) else Color(0xFFFFFFFF)
    val El: Color get() = if (dark) Color(0xFF1B2D49) else Color(0xFFE5E5EA)
    val Seg: Color get() = if (dark) Color(0xFF324D73) else Color(0xFFC7C7CC)
    val Mut: Color get() = if (dark) Color(0xFFA7B7D0) else Color(0xFF6C6C70)
    val Text: Color get() = if (dark) Color(0xFFFFFFFF) else Color(0xFF000000)

    val Focus = Color(0xFF52BDFF)
    val Acc = Color(0xFFFA2D48)
    val Grn = Color(0xFF30D158)
    val Live = Color(0xFFFF453A)
    val Blue = Color(0xFF0A84FF)
    val Orange = Color(0xFFFF9F0A)
    val Gray = Color(0xFF8E8E93)
    val Tints = listOf(Color(0xFF5E5CE6), Color(0xFFFF375F), Color(0xFFFF9F0A), Color(0xFF30B0C7), Color(0xFFBF5AF2))
}

/** A lightweight static gradient and wave; no blur, bitmap or animation on the head unit. */
fun Modifier.neonSurface(
    top: Color,
    middle: Color,
    bottom: Color,
    glow: Color,
    radius: Dp = 22.dp,
    wave: Boolean = true,
): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape)
        .background(Brush.linearGradient(listOf(top, middle, bottom)))
        .drawBehind {
            if (wave) {
                val w = size.width
                val h = size.height
                val ribbon = Path().apply {
                    moveTo(0f, h * 0.83f)
                    cubicTo(w * 0.34f, h * 1.02f, w * 0.62f, h * 0.59f, w, h * 0.72f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(ribbon, Brush.linearGradient(listOf(glow.copy(alpha = 0.07f), glow.copy(alpha = 0.40f))))
            }
        }
        .border(1.dp, Brush.linearGradient(listOf(glow.copy(alpha = 0.72f), glow.copy(alpha = 0.12f), glow.copy(alpha = 0.55f))), shape)
}

/**
 * Lays everything out for a screen [targetDp] tall and scales it to the real one. Head units
 * report a low density (about 160 dpi), which makes ordinary dp sizes tiny; this keeps the
 * buttons and text finger-sized whatever the screen.
 */
@Composable
fun FitHeight(targetDp: Float, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val base = LocalDensity.current
        val d = Density(density = constraints.maxHeight.toFloat() / targetDp, fontScale = base.fontScale)
        CompositionLocalProvider(LocalDensity provides d) { content() }
    }
}

/** A cover: a coloured tile with an icon, the picture drawn over it once it loads. */
@Composable
fun Cover(url: String?, size: Dp, radius: Dp, icon: ImageVector, seed: Int = 0, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(radius)).background(C.Tints[Math.floorMod(seed, C.Tints.size)]),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
        if (!url.isNullOrBlank()) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
    }
}

/** An iOS-style segmented control. */
@Composable
fun Segmented(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.El).padding(3.dp)) {
        items.forEachIndexed { i, label ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (i == selected) C.Seg else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (i == selected) C.Text else C.Mut, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Pill tabs; [trailing] sits at the end of the row. */
@Composable
fun ChipRow(items: List<String>, selected: Int, onSelect: (Int) -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { i, label ->
            Box(
                Modifier.clip(RoundedCornerShape(20.dp))
                    .background(if (i == selected) C.Acc else C.El)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                Text(label, color = if (i == selected) Color.White else C.Mut, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** A pill button, for actions such as Scan or Download. */
@Composable
fun Pill(text: String, color: Color = C.El, textColor: Color = C.Text, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp)).background(color).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

/** A list row: cover, two lines of text, and whatever goes at the end. */
@Composable
fun ListRow(
    cover: @Composable () -> Unit,
    title: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) C.El else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        cover()
        Column(Modifier.weight(1f)) {
            Text(title, color = if (selected) C.Acc else C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = C.Mut, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** A round tap target big enough for a finger in a moving car. */
@Composable
fun IconTap(icon: ImageVector, tint: Color, size: Dp = 28.dp, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
