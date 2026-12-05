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
        Modifier.width(96.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Page.entries.forEach { p ->
            val on = p == page
            Column(
                Modifier.width(86.dp).height(62.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (on) C.Acc.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSelect(p) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(p.icon, null, tint = if (on) C.Acc else C.Mut, modifier = Modifier.size(30.dp))
                Text(p.label, color = if (on) C.Acc else C.Mut, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

    Box(Modifier.fillMaxSize().background(C.Bg).padding(12.dp)) {
        when {
            login -> LoginScreen { login = false }
            full -> FullPlayer(vm) { full = false }
            else -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Rail(page) { page = it }
                Column(
                    Modifier.weight(1.1f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(12.dp),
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
                NowPlayingCard(vm, Modifier.weight(0.9f).fillMaxHeight()) { full = true }
            }
        }
    }
}
