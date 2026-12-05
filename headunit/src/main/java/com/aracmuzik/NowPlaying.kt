package com.aracmuzik

import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
) {
    val fg = if (onArt) Color.White else C.Text
    val inv = if (onArt) Color.Black else C.Bg
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        left()
        IconTap(Icons.Rounded.SkipPrevious, fg, 40.dp) { onPrev() }
        Box(Modifier.size(72.dp).clip(CircleShape).background(fg).clickable { onPlay() }, contentAlignment = Alignment.Center) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = inv, modifier = Modifier.size(40.dp))
        }
        IconTap(Icons.Rounded.SkipNext, fg, 40.dp) { onNext() }
        right()
    }
}

/** The media player's transport. Radio swaps shuffle for a favourite heart and drops repeat. */
@Composable
fun Controls(vm: AracPlayer, song: Song?, onArt: Boolean) {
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
    )
}

@Composable
private fun LivePill(text: String, color: Color) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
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
            song.isRadio() -> Cover(song.artworkAt(300), 140.dp, 28.dp, Icons.Rounded.Radio, seed)
            else -> {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(110.dp))
                AsyncImage(model = song.artworkAt(720), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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

/** The card behind the player: navy by day, glass with a blue glow at night. */
@Composable
private fun NowCard(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier
            .then(if (C.dark) Modifier else Modifier.shadow(8.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000)))
            .clip(shape)
            .background(
                if (C.dark) Brush.verticalGradient(listOf(Color(0x332B6BFF), Color(0x2A7B4DFF)))
                else Brush.verticalGradient(listOf(Color(0xFF0F3E63), Color(0xFF0A2440), Color(0xFF081B33))),
            )
            .then(if (C.dark) Modifier.border(1.5.dp, Color(0x663D9BFF), shape) else Modifier),
        content = content,
    )
}

private val RingColors = listOf(Color(0xFF2B2A9A), Color(0xFF3A2FB5), Color(0xFF5B33C2), Color(0xFF8B3BC0), Color(0xFFC13C9A), Color(0xFFE5476F))
private val RingRadii = listOf(0.95f, 0.78f, 0.62f, 0.48f, 0.35f, 0.24f)

/** The picture for radio: a rounded tile of neon rings with a glowing centre. */
@Composable
private fun RingArt(modifier: Modifier, glow: Color, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A2C8A), Color(0xFF12164F))))
            .border(1.5.dp, Color(0x886A5BFF), shape)
            .drawBehind {
                val c = Offset(size.width / 2f, size.height * 1.0f)
                val base = minOf(size.width, size.height * 1.7f)
                for (i in RingColors.indices) {
                    drawCircle(RingColors[i].copy(alpha = 0.85f), radius = base * RingRadii[i] * 0.62f, center = c)
                }
                drawCircle(
                    Brush.radialGradient(listOf(glow, glow.copy(alpha = 0f)), center = c, radius = base * 0.26f),
                    radius = base * 0.26f, center = c,
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun RoundBtn(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(Color(0x66000000)).border(1.dp, Color(0x33FFFFFF), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp)) }
}

@Composable
private fun LiveBadge(text: String, color: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(24.dp)).background(color).padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White))
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** A still equaliser strip along the bottom edge (night look only). */
@Composable
private fun EqStrip() {
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val n = 56
        val step = size.width / n
        for (i in 0 until n) {
            val hh = size.height * (0.25f + 0.75f * abs(sin(i * 0.9f) * cos(i * 0.37f)))
            val col = lerp(Color(0xFF2D8CFF), Color(0xFFB04DFF), i / (n - 1f))
            drawRect(col.copy(alpha = 0.85f), topLeft = Offset(i * step, size.height - hh), size = Size(step * 0.45f, hh))
        }
    }
}

/** The right-hand card. Radio gets the ring art; a song with a cover fills the whole card. */
@Composable
fun NowPlayingCard(vm: AracPlayer, modifier: Modifier, onExpand: () -> Unit) {
    val fmOn by Fm.active.collectAsStateWithLifecycle()
    if (fmOn) {
        FmCard(modifier, onExpand)
        return
    }
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val playing by vm.isPlaying.collectAsStateWithLifecycle()
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val s = song
    val live = s?.isRadio() == true
    val station = if (live) s?.let { Radio.station(it.videoId) } else null
    val fav = station != null && favs.any { it.uuid == station.uuid }
    val subtitle = when {
        s == null -> "Soldan bir kaynak seç"
        live -> "Canlı radyo"
        else -> s.artist
    }
    NowCard(modifier) {
        if (s == null || live) {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    RingArt(Modifier.fillMaxSize().clickable { onExpand() }, Color(0xFFFF4D5E)) {
                        if (live) Cover(s?.artworkAt(300), 72.dp, 20.dp, Icons.Rounded.Radio, s?.title?.hashCode() ?: 0)
                    }
                    Row(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundBtn(Icons.Rounded.Fullscreen, Color.White) { onExpand() }
                        if (station != null) {
                            RoundBtn(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else Color.White) {
                                Radio.setFavourite(station, !fav)
                            }
                        }
                    }
                    if (live) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) { LiveBadge("CANLI", C.Live) }
                }
                Text(s?.title ?: "Çalan parça yok", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = OnArt, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Transport(
                    left = { Spacer(Modifier.size(52.dp)) },
                    onPrev = { vm.skipPrevious() },
                    playing = playing,
                    onPlay = { vm.togglePlayPause() },
                    onNext = { vm.skipNext() },
                    right = { Spacer(Modifier.size(52.dp)) },
                    onArt = true,
                )
                if (C.dark) EqStrip()
            }
        } else {
            BigArt(s, Modifier.fillMaxSize().clickable { onExpand() })
            Row(Modifier.align(Alignment.TopEnd).padding(10.dp)) { RoundBtn(Icons.Rounded.Fullscreen, Color.White) { onExpand() } }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6050A18))))
                    .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp),
            ) {
                Text(s.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = OnArt, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ProgressBlock(vm, s, true)
                Controls(vm, s, true)
            }
        }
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
        right = { Spacer(Modifier.size(52.dp)) },
        onArt = onArt,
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
    NowCard(modifier) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                RingArt(Modifier.fillMaxSize().clickable { onExpand() }, Color(0xFFFFA531)) { FmDial(46) }
                Row(Modifier.align(Alignment.TopEnd).padding(8.dp)) { RoundBtn(Icons.Rounded.Fullscreen, Color.White) { onExpand() } }
            }
            Text(fmTitle(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (scanning) "Kanallar taranıyor…" else rt.ifBlank { "Canlı radyo" }, color = OnArt, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FmTransport(true)
            if (C.dark) EqStrip()
        }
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
                color = C.Text.copy(alpha = if (d == 0) 1f else if (d == 1) 0.6f else 0.35f),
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

/** Full screen: the cover on the left, the song's details or its lyrics on the right. */
@Composable
fun FullPlayer(vm: AracPlayer, onClose: () -> Unit) {
    val fmOn by Fm.active.collectAsStateWithLifecycle()
    val song by vm.currentSong.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val s = song
    val live = s?.isRadio() == true
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill("‹  Geri", C.Card, C.Acc) { onClose() }
            Text(
                "ŞİMDİ ÇALIYOR · " + if (fmOn) "FM RADYO" else (s?.sourceName()?.uppercase() ?: ""),
                color = C.Mut, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(80.dp))
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(
                Modifier.weight(0.85f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card),
                contentAlignment = Alignment.Center,
            ) {
                val side = minOf(maxWidth, maxHeight) - 20.dp
                if (fmOn) {
                    Box(Modifier.size(side).clip(RoundedCornerShape(28.dp)).background(C.Orange), contentAlignment = Alignment.Center) { FmDial(60) }
                } else {
                    BigArt(s, Modifier.size(side).clip(RoundedCornerShape(28.dp)))
                }
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (fmOn) {
                    Text(fmTitle(), color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("FM radyo", color = C.Mut, fontSize = 15.sp)
                    Box(Modifier.weight(1f).fillMaxWidth()) { FmInfoView() }
                } else {
                    Text(s?.title ?: "Çalan parça yok", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (live) "Canlı radyo" else (s?.artist ?: ""), color = C.Mut, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!live) Segmented(listOf("Bilgi", "Sözler"), tab, { tab = it })
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (tab == 1 && !live) LyricsView(vm) else InfoView(vm, s)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 6.dp)) {
            if (fmOn) {
                LivePill("FM", C.Orange)
                FmTransport(false)
            } else {
                ProgressBlock(vm, s, false)
                Controls(vm, s, false)
            }
        }
    }
}
