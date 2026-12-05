package com.aracmuzik

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

/** The colours: an Apple-style dark scheme with one red accent. */
object C {
    val Bg = Color(0xFF000000)
    val Card = Color(0xFF1C1C1E)
    val El = Color(0xFF2C2C2E)
    val Seg = Color(0xFF636366)
    val Mut = Color(0xFF8E8E93)
    val Acc = Color(0xFFFA2D48)
    val Grn = Color(0xFF30D158)
    val Live = Color(0xFFFF453A)
    val Blue = Color(0xFF0A84FF)
    val Orange = Color(0xFFFF9F0A)
    val Tints = listOf(Color(0xFF5E5CE6), Color(0xFFFF375F), Color(0xFFFF9F0A), Color(0xFF30B0C7), Color(0xFFBF5AF2))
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
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(C.El).padding(2.dp)) {
        items.forEachIndexed { i, label ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                    .background(if (i == selected) C.Seg else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (i == selected) Color.White else C.Mut, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Pill tabs; [trailing] sits at the end of the row. */
@Composable
fun ChipRow(items: List<String>, selected: Int, onSelect: (Int) -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { i, label ->
            Box(
                Modifier.clip(RoundedCornerShape(18.dp))
                    .background(if (i == selected) C.Acc else C.El)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(label, color = if (i == selected) Color.White else C.Mut, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** A small pill button, for actions such as Scan or Download all. */
@Composable
fun Pill(text: String, color: Color = C.El, textColor: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(18.dp)).background(color).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) C.El else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        cover()
        Column(Modifier.weight(1f)) {
            Text(title, color = if (selected) C.Acc else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = C.Mut, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** A round tap target big enough for a finger in a moving car. */
@Composable
fun IconTap(icon: ImageVector, tint: Color, size: Dp = 26.dp, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
