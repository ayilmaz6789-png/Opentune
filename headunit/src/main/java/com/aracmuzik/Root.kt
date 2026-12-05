package com.aracmuzik

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

enum class Page(val label: String, val icon: ImageVector) {
    Home("Ana sayfa", Icons.Rounded.Home),
    Radio("Radyo", Icons.Rounded.Radio),
    Music("Müzik", Icons.Rounded.MusicNote),
    Yt("YT Music", Icons.Rounded.LibraryMusic),
    Settings("Ayarlar", Icons.Rounded.Settings),
}

@Composable
private fun Rail(page: Page, onSelect: (Page) -> Unit) {
    Column(
        Modifier.width(88.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp))
            .background(if (C.dark) Brush.verticalGradient(listOf(Color(0xFF14233F), Color(0xFF09162A))) else Brush.verticalGradient(listOf(C.Card, C.Card)))
            .border(1.dp, if (C.dark) Color(0xFF254C77) else C.El, RoundedCornerShape(22.dp)).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Page.entries.forEach { p ->
            val on = p == page
            Column(
                Modifier.width(78.dp).weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (on && C.dark) Brush.verticalGradient(listOf(Color(0xFF14558A), Color(0xFF11345C))) else Brush.verticalGradient(listOf(if (on) C.Acc.copy(alpha = 0.15f) else Color.Transparent, if (on) C.Acc.copy(alpha = 0.08f) else Color.Transparent)))
                    .border(1.dp, if (on && C.dark) C.Focus.copy(alpha = 0.7f) else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onSelect(p) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(p.icon, null, tint = if (on && C.dark) C.Focus else if (on) C.Acc else C.Mut, modifier = Modifier.size(28.dp))
                Text(p.label, color = if (on && !C.dark) C.Acc else C.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AracRoot(vm: AracPlayer) {
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var radioMode by rememberSaveable { mutableIntStateOf(0) }
    var full by rememberSaveable { mutableStateOf(false) }
    var login by remember { mutableStateOf(false) }
    val playing by vm.isPlaying.collectAsStateWithLifecycle()

    // The FM radio and the media player share the speakers: whichever starts last wins.
    LaunchedEffect(Unit) { Fm.pausePlayer = { vm.player.pause() } }
    LaunchedEffect(playing) { if (playing && Fm.active.value) Fm.release() }

    BackHandler(full || login || page != Page.Home) {
        when {
            login -> login = false
            full -> full = false
            else -> page = Page.Home
        }
    }

    Box(Modifier.fillMaxSize().background(if (C.dark) Brush.linearGradient(listOf(Color(0xFF061321), Color(0xFF101837), Color(0xFF050C1A))) else Brush.linearGradient(listOf(C.Bg, C.Bg))).padding(10.dp)) {
        when {
            login -> LoginScreen { login = false }
            full -> FullPlayer(vm) { full = false }
            else -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Rail(page) { page = it }
                Column(
                    Modifier.weight(1.0f).fillMaxHeight().clip(RoundedCornerShape(22.dp))
                        .background(if (page == Page.Home && C.dark) Color.Transparent else C.Card)
                        .padding(if (page == Page.Home && C.dark) 0.dp else 10.dp),
                ) {
                    when (page) {
                        Page.Home -> HomePage { target, mode ->
                            page = target
                            if (mode != null) radioMode = mode
                        }
                        Page.Radio -> RadioPage(vm, radioMode) { radioMode = it }
                        Page.Music -> MusicPage(vm)
                        Page.Yt -> YtPage(vm) { login = true }
                        Page.Settings -> SettingsPage { login = true }
                    }
                }
                NowPlayingCard(vm, Modifier.weight(1.0f).fillMaxHeight()) { full = true }
            }
        }
    }
}
