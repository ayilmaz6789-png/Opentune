package com.aracmuzik

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Language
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

private data class SourceTab(val label: String, val icon: ImageVector, val page: Page, val mode: Int = 0)
@Composable
private fun SourceBar(page: Page, mode: Int, compact: Boolean, onSelect: (Page, Int) -> Unit) {
    val tabs = listOf(SourceTab(if (compact) "Radyo" else "İnternet Radyo", Icons.Rounded.Language, Page.Radio),
        SourceTab("FM Radyo", Icons.Rounded.CellTower, Page.Radio, 1),
        SourceTab("Müzik", Icons.Rounded.MusicNote, Page.Music),
        SourceTab("YT Music", Icons.Rounded.PlayCircleFilled, Page.Yt))
    Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tabs.forEach { tab ->
            val selected = page == tab.page && (page != Page.Radio || mode == tab.mode)
            val shape = RoundedCornerShape(16.dp)
            val top = if (selected) Color(0xFF197CB7) else if (C.dark) Color(0xFF324A63) else C.El
            val bottom = if (selected) Color(0xFF124B8C) else C.Card
            Box(Modifier.weight(1f).fillMaxHeight().clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(1.dp, if (selected) C.Focus else C.Seg.copy(alpha = 0.65f), shape)
                .clickable(onClickLabel = tab.label) { onSelect(tab.page, tab.mode) }.padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center) {
                val tint = if (selected) Color.White else C.Text
                if (compact) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(tab.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                    Text(tab.label, color = tint, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(tab.icon, null, tint = tint, modifier = Modifier.size(25.dp))
                    Text(tab.label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(C.Card)
            .border(1.dp, if (page == Page.Settings) C.Focus else C.El, RoundedCornerShape(14.dp))
            .clickable(onClickLabel = "Ayarlar") { onSelect(Page.Settings, mode) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Settings, "Ayarlar", tint = C.Text, modifier = Modifier.size(24.dp))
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
            else -> { page = Page.Home; radioMode = 0 }
        }
    }

    val states = rememberSaveableStateHolder()
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Bg).padding(8.dp)) {
        val narrow = maxWidth < 540.dp
        // Keep the source composition alive while the full player covers it.
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (page == Page.Home) SourceBar(page, radioMode, narrow) { target, mode -> page = target; radioMode = mode }
            else Row(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.verticalGradient(listOf(C.El, C.Card))).padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { page = Page.Home }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, "Ana sayfa", tint = C.Text, modifier = Modifier.size(27.dp)) }
                val icon = when (page) { Page.Radio -> if (radioMode == 0) Icons.Rounded.Language else Icons.Rounded.CellTower; Page.Yt -> Icons.Rounded.PlayCircleFilled; else -> page.icon }
                Icon(icon, null, tint = C.Focus, modifier = Modifier.size(24.dp))
                Text(when (page) { Page.Radio -> if (radioMode == 0) "İnternet Radyo" else "FM Radyo"; else -> page.label }, color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 8.dp))
                Box(Modifier.size(40.dp).clickable { page = Page.Settings }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Settings, "Ayarlar", tint = C.Mut, modifier = Modifier.size(24.dp)) }
            }
            val content: @Composable (Modifier) -> Unit = { mod ->
                Column(mod.clip(RoundedCornerShape(18.dp)).background(C.Card).padding(8.dp)) {
                    states.SaveableStateProvider(page.name + if (page == Page.Radio) radioMode.toString() else "") {
                        when (page) {
                            Page.Home -> RadioPage(vm, 0) {}
                            Page.Radio -> RadioPage(vm, radioMode) { radioMode = it }
                            Page.Music -> MusicPage(vm)
                            Page.Yt -> YtPage(vm, onLogin = { login = true }, onPlay = { full = true })
                            Page.Settings -> SettingsPage { login = true }
                        }
                    }
                }
            }
            if (page == Page.Yt || page == Page.Settings || narrow) {
                content(Modifier.weight(1f).fillMaxWidth())
                MiniPlayer(vm, Modifier.fillMaxWidth().height(60.dp)) { full = true }
            } else Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                content(Modifier.weight(1.75f).fillMaxHeight())
                NowPlayingCard(vm, Modifier.weight(1f).fillMaxHeight()) { full = true }
            }
        }
        if (login || full) {
            Box(Modifier.fillMaxSize().zIndex(1f).background(C.Bg).clickable(enabled = true, onClick = {})) {
                if (login) LoginScreen { login = false }
                else FullPlayer(vm) { full = false }
            }
            BackHandler { if (login) login = false else full = false }
        }
    }
}
