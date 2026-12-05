package com.aracmuzik

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.opentune.data.local.LocalMusic
import com.opentune.data.lyrics.Lyrics
import com.opentune.data.lyrics.lyricsOffset
import com.opentune.data.model.Song
import com.opentune.data.model.artworkAt
import com.opentune.data.radio.Radio
import kotlin.math.abs

fun Song.isRadio() = Radio.isRadio(videoId)

private fun Song.sourceName() = when {
    Radio.isRadio(videoId) -> "İnternet radyo"
    LocalMusic.isLocal(videoId) -> "Cihaz müziği"
    else -> "YT Music"
}

/** A seek bar: tap anywhere on it to jump there. */
@Composable
fun ProgressBar(position: Long, duration: Long, onSeek: (Long) -> Unit) {
    var width by remember { mutableIntStateOf(1) }
    val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Box(
        Modifier.fillMaxWidth().height(30.dp)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(duration) { detectTapGestures { o -> if (duration > 0) onSeek((o.x / width * duration).toLong()) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(C.El))
        Box(Modifier.fillMaxWidth(fraction).height(5.dp).clip(CircleShape).background(Color.White))
    }
}

/** The transport buttons. Radio swaps shuffle for a favourite heart and drops repeat. */
@Composable
fun Controls(vm: AracPlayer, song: Song?) {
    val playing by vm.isPlaying.collectAsStateWithLifecycle()
    val shuffle by vm.shuffle.collectAsStateWithLifecycle()
    val repeat by vm.repeat.collectAsStateWithLifecycle()
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val live = song?.isRadio() == true
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        if (live) {
            val station = song?.let { Radio.station(it.videoId) }
            val fav = station != null && favs.any { it.uuid == station.uuid }
            IconTap(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else C.Mut) {
                if (station != null) Radio.setFavourite(station, !fav)
            }
        } else {
            IconTap(Icons.Rounded.Shuffle, if (shuffle) C.Acc else C.Mut) { vm.toggleShuffle() }
        }
        IconTap(Icons.Rounded.SkipPrevious, Color.White, 36.dp) { vm.skipPrevious() }
        Box(
            Modifier.size(66.dp).clip(CircleShape).background(Color.White).clickable { vm.togglePlayPause() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(36.dp))
        }
        IconTap(Icons.Rounded.SkipNext, Color.White, 36.dp) { vm.skipNext() }
        if (live) {
            Spacer(Modifier.size(48.dp))
        } else {
            IconTap(
                if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                if (repeat == Player.REPEAT_MODE_OFF) C.Mut else C.Acc,
            ) { vm.cycleRepeat() }
        }
    }
}

@Composable
private fun LivePill() {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(C.Live).padding(horizontal = 14.dp, vertical = 4.dp)) {
            Text("● CANLI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProgressBlock(vm: AracPlayer, song: Song?) {
    val position by vm.position.collectAsStateWithLifecycle()
    val duration by vm.durationMs.collectAsStateWithLifecycle()
    if (song?.isRadio() == true) {
        LivePill()
    } else {
        ProgressBar(position, duration) { vm.seekTo(it) }
        Row(Modifier.fillMaxWidth()) {
            Text(formatMs(position), color = C.Mut, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(formatMs(duration), color = C.Mut, fontSize = 11.sp)
        }
    }
}

/** The right-hand card: what is playing, with its controls. */
@Composable
fun NowPlayingCard(vm: AracPlayer, modifier: Modifier, onExpand: () -> Unit) {
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val s = song
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ŞİMDİ ÇALIYOR", color = C.Mut, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconTap(Icons.Rounded.Fullscreen, C.Acc, 28.dp) { onExpand() }
        }
        Column(
            Modifier.fillMaxWidth().clickable { onExpand() },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Cover(
                s?.artworkAt(480), 104.dp, 22.dp,
                if (s?.isRadio() == true) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                s?.title?.hashCode() ?: 0,
            )
            Text(s?.title ?: "Çalan parça yok", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(
                when {
                    s == null -> "Soldan bir kaynak seç"
                    s.isRadio() -> "Canlı radyo"
                    else -> s.artist
                },
                color = C.Mut, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Column {
            ProgressBlock(vm, s)
            Controls(vm, s)
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, color = C.Mut, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.4f), textAlign = TextAlign.End)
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
                color = Color.White.copy(alpha = if (d == 0) 1f else if (d == 1) 0.6f else 0.35f),
                fontSize = if (d == 0) 21.sp else 17.sp,
                fontWeight = if (d == 0) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clickable { onSeek(line.startMs) }.padding(vertical = 6.dp),
            )
        }
        item { Spacer(Modifier.height(120.dp)) }
    }
}

/** The lyrics, moving only inside their own card. */
@Composable
private fun LyricsView(vm: AracPlayer) {
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val position by vm.position.collectAsStateWithLifecycle()
    when (val l = lyrics) {
        null -> Text("Sözler aranıyor veya bu şarkı için bulunamadı", color = C.Mut, fontSize = 14.sp)
        is Lyrics.Plain -> LazyColumn(Modifier.fillMaxSize()) {
            item { Text(l.text, color = Color.White, fontSize = 16.sp, lineHeight = 24.sp) }
        }
        is Lyrics.Synced -> SyncedLyrics(l, position + lyricsOffset(null, l)) { vm.seekTo(it - lyricsOffset(null, l)) }
    }
}

/** Full screen: the cover on the left, the song's details or its lyrics on the right. */
@Composable
fun FullPlayer(vm: AracPlayer, onClose: () -> Unit) {
    val song by vm.currentSong.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val s = song
    val live = s?.isRadio() == true
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill("‹  Geri", C.Card, C.Acc) { onClose() }
            Text("ŞİMDİ ÇALIYOR · ${s?.sourceName()?.uppercase() ?: ""}", color = C.Mut, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Spacer(Modifier.size(60.dp))
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(
                Modifier.weight(0.85f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card),
                contentAlignment = Alignment.Center,
            ) {
                val side = minOf(maxWidth, maxHeight) - 28.dp
                Cover(
                    s?.artworkAt(600), side, 28.dp,
                    if (live) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                    s?.title?.hashCode() ?: 0,
                )
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(s?.title ?: "Çalan parça yok", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (live) "Canlı radyo" else (s?.artist ?: ""), color = C.Mut, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!live) Segmented(listOf("Bilgi", "Sözler"), tab, { tab = it })
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (tab == 1 && !live) LyricsView(vm) else InfoView(vm, s)
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 6.dp)) {
            ProgressBlock(vm, s)
            Controls(vm, s)
        }
    }
}
