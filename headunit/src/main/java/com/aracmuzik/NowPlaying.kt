package com.aracmuzik

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.opentune.data.download.Downloads
import com.opentune.data.model.PLAYER_ART_PX
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.opentune.data.local.LocalMusic
import com.opentune.data.lyrics.Lyrics
import com.opentune.data.lyrics.lyricsOffset
import com.opentune.data.model.Song
import com.opentune.data.model.artworkAt
import com.opentune.data.radio.Radio
import kotlin.math.abs

private val OnArt = Color(0xFFD1D1D6)
private val Scrim = Color(0xD9000000)

fun Song.isRadio() = Radio.isRadio(videoId)

private fun Song.sourceName() = when {
    Radio.isRadio(videoId) -> "İnternet radyo"
    LocalMusic.isLocal(videoId) -> "Cihaz müziği"
    else -> "YT Music"
}

/** A seek bar: tap anywhere on it to jump there. */
@Composable
fun ProgressBar(position: Long, duration: Long, dark: Boolean, onSeek: (Long) -> Unit) {
    var width by remember { mutableIntStateOf(1) }
    val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Box(
        Modifier.fillMaxWidth().height(34.dp)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(duration) { detectTapGestures { o -> if (duration > 0) onSeek((o.x / width * duration).toLong()) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(if (dark) Color(0x55FFFFFF) else C.El))
        Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(if (dark) Color.White else C.Text))
    }
}

/**
 * The transport row shared by the player and the FM radio: [left] and [right] are the
 * side buttons, the middle three are previous, play/pause and next. [onArt] draws it
 * in white, for use on top of a cover.
 */
@Composable
fun Transport(
    left: @Composable () -> Unit,
    onPrev: () -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    right: @Composable () -> Unit,
    onArt: Boolean,
    compact: Boolean = false,
) {
    val fg = if (onArt) Color.White else C.Text
    val inv = if (onArt) Color.Black else C.Bg
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val small = compact || maxWidth < 285.dp
        val side = if (small) minOf(52.dp, maxWidth * 0.26f) else 52.dp
        val playSize = if (small) minOf(60.dp, maxWidth * 0.36f) else 72.dp
        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (small) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            if (!small) left()
            TransportTap(Icons.Rounded.SkipPrevious, "Önceki", fg, side, onPrev)
            Box(Modifier.size(playSize).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFF87D6FA), Color(0xFF3289C6))))
                .border(2.dp, if (onArt) C.Focus.copy(alpha = 0.65f) else C.Focus, CircleShape)
                .clickable(onClickLabel = if (playing) "Duraklat" else "Oynat", onClick = onPlay),
                contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "Duraklat" else "Oynat", tint = Color(0xFF071B32), modifier = Modifier.size(playSize * 0.58f))
            }
            TransportTap(Icons.Rounded.SkipNext, "Sonraki", fg, side, onNext)
            if (!small) right()
        }
    }
}

@Composable
private fun TransportTap(icon: ImageVector, label: String, tint: Color, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(if (C.dark || tint == Color.White) Color(0xFF344B63) else C.El, if (C.dark || tint == Color.White) Color(0xFF192D42) else C.Card))).border(1.dp, C.Focus.copy(alpha = 0.23f), RoundedCornerShape(15.dp)).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(size * 0.74f))
    }
}

/** The media player's transport. Radio swaps shuffle for a favourite heart and drops repeat. */
@Composable
fun Controls(vm: AracPlayer, song: Song?, onArt: Boolean, compact: Boolean = false) {
    val playing by vm.isPlaying.collectAsStateWithLifecycle()
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val repeat by vm.repeat.collectAsStateWithLifecycle()
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val live = song?.isRadio() == true
    val mut = if (onArt) OnArt else C.Mut
    Transport(
        left = {
            if (live) {
                val station = song?.let { Radio.station(it.videoId) }
                val fav = station != null && favs.any { it.uuid == station.uuid }
                IconTap(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else mut) {
                    if (station != null) Radio.setFavourite(station, !fav)
                }
            } else {
                IconTap(Icons.Rounded.Shuffle, if (shuffle) C.Acc else mut) { vm.toggleShuffle() }
            }
        },
        onPrev = { vm.skipPrevious() },
        playing = playing,
        onPlay = { vm.togglePlayPause() },
        onNext = { vm.skipNext() },
        right = {
            if (live) {
                Spacer(Modifier.size(52.dp))
            } else {
                IconTap(
                    if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    if (repeat == Player.REPEAT_MODE_OFF) mut else C.Acc,
                ) { vm.cycleRepeat() }
            }
        },
        onArt = onArt,
        compact = compact || live,
    )
}

@Composable
private fun LivePill(text: String, color: Color) {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(color).padding(horizontal = 16.dp, vertical = 5.dp)) {
            Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProgressBlock(vm: AracPlayer, song: Song?, onArt: Boolean) {
    val position by vm.position.collectAsStateWithLifecycle()
    val duration by vm.durationMs.collectAsStateWithLifecycle()
    if (song?.isRadio() == true) {
        LivePill("● CANLI", C.Live)
    } else {
        ProgressBar(position, duration, onArt) { vm.seekTo(it) }
        Row(Modifier.fillMaxWidth()) {
            Text(formatMs(position), color = if (onArt) OnArt else C.Mut, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(formatMs(duration), color = if (onArt) OnArt else C.Mut, fontSize = 12.sp)
        }
    }
}

/** The cover, drawn as large as the space allows (it fills the whole card). */
@Composable
private fun BigArt(song: Song?, modifier: Modifier) {
    val seed = song?.title?.hashCode() ?: 0
    Box(modifier.background(C.Tints[Math.floorMod(seed, C.Tints.size)]), contentAlignment = Alignment.Center) {
        when {
            song == null -> Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(110.dp))
            song.isRadio() -> Cover(song.artworkAt(720), 140.dp, 28.dp, Icons.Rounded.Radio, seed)
            else -> {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(110.dp))
                AsyncImage(model = Downloads.artFor(song.videoId)?.absolutePath ?: song.artworkAt(PLAYER_ART_PX), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun ExpandChip(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(10.dp).size(52.dp).clip(CircleShape).background(Color(0x99000000)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Fullscreen, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
}

/** Small actions live at the top, leaving the transport a full-width three-button row. */
@Composable
private fun PlayerAction(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0x66101C32))
        .border(1.dp, Color(0xFF526AA4), CircleShape).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun RadioHeart(song: Song?) {
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val station = song?.let { Radio.station(it.videoId) }
    val fav = station != null && favs.any { it.uuid == station.uuid }
    PlayerAction(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favori",
        if (fav) C.Acc else Color.White) { if (station != null) Radio.setFavourite(station, !fav) }
}

@Composable
private fun FmHeart() {
    val freq by Fm.freq.collectAsStateWithLifecycle()
    val favs by Fm.favourites.collectAsStateWithLifecycle()
    val fav = freq in favs
    PlayerAction(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favori",
        if (fav) C.Acc else Color.White) { Fm.toggleFavourite(freq) }
}

@Composable
private fun MusicActions(vm: AracPlayer) {
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val repeat by vm.repeat.collectAsStateWithLifecycle()
    PlayerAction(Icons.Rounded.Shuffle, "Karışık", if (shuffle) C.Focus else Color.White) { vm.toggleShuffle() }
    PlayerAction(if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
        "Tekrar", if (repeat != Player.REPEAT_MODE_OFF) C.Focus else Color.White) { vm.cycleRepeat() }
}

private fun Modifier.playerSurface(fm: Boolean = false): Modifier = neonSurface(
    Color(0xFF173951), Color(0xFF102A40), Color(0xFF081723), Color(0xFF45B8E7), 16.dp
)

@Composable
fun NowPlayingCard(vm: AracPlayer, modifier: Modifier, onExpand: () -> Unit) {
    val fmOn by Fm.active.collectAsStateWithLifecycle()
    if (fmOn) { FmCard(modifier, onExpand); return }
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val s = song
    Column(modifier.playerSurface().padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ŞİMDİ ÇALIYOR", color = OnArt, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            if (s?.isRadio() == true) RadioHeart(s) else MusicActions(vm)
            PlayerAction(Icons.Rounded.Fullscreen, "Tam ekran", onClick = onExpand)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = minOf(maxHeight, maxWidth * 0.43f, 150.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (side > 0.dp) BigArt(s, Modifier.size(side).clip(RoundedCornerShape(13.dp)).clickable(onClick = onExpand))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(s?.title ?: "Çalan parça yok", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (s?.isRadio() == true) "İnternet radyo" else s?.artist.orEmpty(), color = OnArt, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (s?.isRadio() == true) Text("● CANLI", color = Color(0xFFFF9BAA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (s?.isRadio() != true) ProgressBlock(vm, s, true)
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Focus.copy(alpha = 0.25f)))
        Controls(vm, s, true, compact = true)
    }
}

@Composable
fun MiniPlayer(vm: AracPlayer, modifier: Modifier, onExpand: () -> Unit) {
    val fm by Fm.active.collectAsStateWithLifecycle()
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val playing by vm.isPlaying.collectAsStateWithLifecycle()
    val audio by Fm.audioOn.collectAsStateWithLifecycle()
    val freq by Fm.freq.collectAsStateWithLifecycle()
    Row(modifier.clip(RoundedCornerShape(13.dp)).background(Brush.verticalGradient(listOf(C.El, C.Card))).border(1.dp, C.El, RoundedCornerShape(13.dp)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Cover(if (fm) null else song?.let { Downloads.artFor(it.videoId)?.absolutePath ?: it.artworkAt(480) }, 43.dp, 9.dp, if (fm) Icons.Rounded.Radio else Icons.Rounded.MusicNote)
        Column(Modifier.weight(1f).clickable(onClick = onExpand)) {
            Text(if (fm) Fm.format(freq) + " MHz" else song?.title ?: "Çalan parça yok", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (fm) "FM Radyo" else song?.artist.orEmpty(), color = C.Mut, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TransportTap(Icons.Rounded.SkipPrevious, "Önceki", C.Text, 40.dp) { if (fm) Fm.seek(false) else vm.skipPrevious() }
        Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF389ED4)).clickable { if (fm) Fm.toggle() else vm.togglePlayPause() }, contentAlignment = Alignment.Center) {
            Icon(if (if (fm) audio else playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", tint = Color.White, modifier = Modifier.size(28.dp))
        }
        TransportTap(Icons.Rounded.SkipNext, "Sonraki", C.Text, 40.dp) { if (fm) Fm.seek(true) else vm.skipNext() }
        Box(Modifier.size(40.dp).clickable(onClick = onExpand), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Fullscreen, "Tam ekran", tint = C.Text, modifier = Modifier.size(25.dp)) }
    }
}

// ---------------------------------------------------------------- FM

@Composable
private fun FmTransport(onArt: Boolean) {
    val audio by Fm.audioOn.collectAsStateWithLifecycle()
    val freq by Fm.freq.collectAsStateWithLifecycle()
    val favs by Fm.favourites.collectAsStateWithLifecycle()
    val fav = freq in favs
    val mut = if (onArt) OnArt else C.Mut
    Transport(
        left = { IconTap(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else mut) { Fm.toggleFavourite(freq) } },
        onPrev = { Fm.seek(false) },
        playing = audio,
        onPlay = { Fm.toggle() },
        onNext = { Fm.seek(true) },
        right = {},
        onArt = onArt,
        compact = true,
    )
}

/** The big frequency read-out with fine-tune arrows either side. */
@Composable
private fun FmDial(size: Int) {
    val freq by Fm.freq.collectAsStateWithLifecycle()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("FM", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.Rounded.ChevronLeft, Color.White, 36.dp) { Fm.nudge(-1) }
            Text(Fm.format(freq), color = Color.White, fontSize = size.sp, fontWeight = FontWeight.Bold)
            IconTap(Icons.Rounded.ChevronRight, Color.White, 36.dp) { Fm.nudge(1) }
        }
        Text("MHz", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
    }
}

@Composable
private fun fmTitle(): String {
    val name by Fm.name.collectAsStateWithLifecycle()
    val ps by Fm.ps.collectAsStateWithLifecycle()
    return name.ifBlank { ps }.ifBlank { "FM radyo" }
}

@Composable
private fun FmCard(modifier: Modifier, onExpand: () -> Unit) {
    val rt by Fm.rt.collectAsStateWithLifecycle()
    val scanning by Fm.scanning.collectAsStateWithLifecycle()
    Column(modifier.playerSurface(fm = true).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            PlayerAction(Icons.Rounded.Fullscreen, "Tam ekran", onClick = onExpand)
            FmHeart()
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            FmDial(if (maxWidth < 220.dp) 32 else 44)
        }
        Text(fmTitle(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(if (scanning) "Kanallar taranıyor…" else rt.ifBlank { "Canlı radyo" }, color = OnArt, fontSize = 13.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        LivePill("FM", C.Orange)
        FmTransport(true)
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, color = C.Mut, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.4f), textAlign = TextAlign.End)
    }
}

@Composable
private fun InfoView(vm: AracPlayer, song: Song?) {
    val format by vm.format.collectAsStateWithLifecycle()
    val line = AracPlayer.formatLine(format)
    Column(Modifier.fillMaxWidth()) {
        if (song == null) {
            Text("Çalan bir şey yok", color = C.Mut)
        } else if (song.isRadio()) {
            val st = Radio.station(song.videoId)
            KeyValue("İstasyon", song.title)
            st?.details?.takeIf { it.isNotBlank() }?.let { KeyValue("Bilgi", it) }
            if (line.isNotBlank()) KeyValue("Ses", line)
            KeyValue("Kaynak", song.sourceName())
        } else {
            KeyValue("Parça", song.title)
            KeyValue("Sanatçı", song.artist)
            song.albumName?.takeIf { it.isNotBlank() }?.let { KeyValue("Albüm", it) }
            if (line.isNotBlank()) KeyValue("Ses", line)
            KeyValue("Kaynak", song.sourceName())
        }
    }
}

@Composable
private fun FmInfoView() {
    val freq by Fm.freq.collectAsStateWithLifecycle()
    val name by Fm.name.collectAsStateWithLifecycle()
    val ps by Fm.ps.collectAsStateWithLifecycle()
    val rt by Fm.rt.collectAsStateWithLifecycle()
    val pty by Fm.pty.collectAsStateWithLifecycle()
    val stereo by Fm.stereo.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth()) {
        KeyValue("Frekans", Fm.format(freq) + " MHz")
        KeyValue("İstasyon", name.ifBlank { "—" })
        KeyValue("RDS adı (PS)", ps.ifBlank { "—" })
        KeyValue("Radyo metni (RT)", rt.ifBlank { "—" })
        KeyValue("Program türü", if (pty in 1 until Fm.ptyNames.size) Fm.ptyNames[pty] else "—")
        KeyValue("Ses", if (stereo) "Stereo" else "Mono / bilinmiyor")
    }
}

@Composable
private fun SyncedLyrics(lyrics: Lyrics.Synced, position: Long, onSeek: (Long) -> Unit) {
    val lines = lyrics.lines
    val state = rememberLazyListState()
    val active = lines.indexOfLast { it.startMs <= position }.coerceAtLeast(0)
    LaunchedEffect(active) {
        state.animateScrollToItem(active, scrollOffset = -(state.layoutInfo.viewportSize.height / 3))
    }
    LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(lines) { i, line ->
            val d = abs(i - active)
            Text(
                line.text.ifBlank { "♪" },
                color = if (d == 0) C.Focus else C.Text.copy(alpha = if (d == 1) 0.7f else 0.45f),
                fontSize = if (d == 0) 24.sp else 19.sp,
                fontWeight = if (d == 0) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clickable { onSeek(line.startMs) }.padding(vertical = 7.dp),
            )
        }
        item { Spacer(Modifier.height(140.dp)) }
    }
}

/** The lyrics, moving only inside their own card. */
@Composable
private fun LyricsView(vm: AracPlayer) {
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val position by vm.position.collectAsStateWithLifecycle()
    when (val l = lyrics) {
        null -> Text("Sözler aranıyor veya bu şarkı için bulunamadı", color = C.Mut, fontSize = 15.sp)
        is Lyrics.Plain -> LazyColumn(Modifier.fillMaxSize()) {
            item { Text(l.text, color = C.Text, fontSize = 18.sp, lineHeight = 26.sp) }
        }
        is Lyrics.Synced -> SyncedLyrics(l, position + lyricsOffset(null, l)) { vm.seekTo(it - lyricsOffset(null, l)) }
    }
}

/** Full-screen: art, controls, optional timed lyrics in separate columns. */
@Composable
fun FullPlayer(vm: AracPlayer, onClose: () -> Unit) {
    val fmOn by Fm.active.collectAsStateWithLifecycle()
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val s = song
    val live = s?.isRadio() == true
    val format by vm.format.collectAsStateWithLifecycle()
    val liked by com.opentune.data.library.LibraryStore.liked.collectAsStateWithLifecycle()
    var lyrics by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(C.Card).pointerInput(Unit) {
            var drag = 0f
            detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = { if (drag > 34.dp.toPx()) onClose() }) { change, amount -> change.consume(); drag += amount }
        }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("‹  Geri", C.El, C.Text) { onClose() }
            Text("ŞİMDİ ÇALIYOR", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            if (!fmOn && !live) {
                Text("Şarkı Sözleri", color = C.Text, fontSize = 13.sp)
                Switch(checked = lyrics, onCheckedChange = { lyrics = it }, modifier = Modifier.padding(horizontal = 5.dp))
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val showSide = lyrics && !fmOn && !live && maxWidth >= 550.dp
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                BoxWithConstraints(Modifier.weight(if (showSide) 0.85f else 1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    val side = minOf(maxWidth, maxHeight) - 12.dp
                    if (side > 0.dp) {
                        if (fmOn) Box(Modifier.size(side).playerSurface(true), contentAlignment = Alignment.Center) { FmDial(44) }
                        else BigArt(s, Modifier.size(side).clip(RoundedCornerShape(18.dp)).pointerInput(Unit) {
                            var drag = 0f
                            detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = { if (drag > 40.dp.toPx()) onClose() }) { change, amount -> change.consume(); drag += amount }
                        })
                    }
                }
                Column(Modifier.weight(1.25f).fillMaxHeight().padding(6.dp), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (fmOn) fmTitle() else s?.title ?: "Çalan parça yok", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (fmOn) FmHeart() else if (live) RadioHeart(s) else if (s != null) IconTap(if (liked.any { it.videoId == s.videoId }) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, C.Focus) { vm.toggleLike(s) }
                    }
                    Text(if (fmOn) "FM Radyo" else s?.artist.orEmpty(), color = C.Mut, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val line = AracPlayer.formatLine(format)
                    if (!fmOn && line.isNotBlank()) Text(line, color = C.Focus, fontSize = 12.sp, maxLines = 2)
                    if (lyrics && !showSide && !fmOn && !live) Box(Modifier.weight(1f).fillMaxWidth()) { LyricsView(vm) }
                    else Spacer(Modifier.height(16.dp))
                    if (fmOn) FmTransport(false) else {
                        ProgressBlock(vm, s, false)
                        if (showSide) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { MusicActions(vm) }
                        Controls(vm, s, false, compact = showSide)
                    }
                }
                if (showSide) Column(Modifier.weight(1.05f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(C.Card).border(1.dp, C.El, RoundedCornerShape(16.dp)).padding(12.dp)) {
                    Text("Şarkı Sözleri", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f).fillMaxWidth()) { LyricsView(vm) }
                }
            }
        }
    }
}
