package com.aracmuzik

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.opentune.data.library.LibraryStore
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opentune.data.Collection as YtCollection
import com.opentune.data.MusicRepository
import com.opentune.data.account.AccountStore
import com.opentune.data.download.DownloadState
import com.opentune.data.download.Downloads
import com.opentune.data.download.DownloadedLists
import androidx.activity.compose.BackHandler
import com.opentune.data.history.History
import com.opentune.data.local.LocalMusic
import com.opentune.data.model.HomeShelf
import com.opentune.data.model.ROW_ART_PX
import com.opentune.data.model.ShelfItem
import com.opentune.data.model.Song
import com.opentune.data.model.artworkAt
import com.opentune.data.radio.Radio
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.AudioQuality
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun Hint(text: String) {
    Text(text, color = C.Mut, fontSize = 14.sp, modifier = Modifier.padding(8.dp))
}

// ---------------------------------------------------------------- Home

@Composable
private fun RowScope.Tile(title: String, sub: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    val top = if (C.dark) color.copy(alpha = 1f) else color
    val middle = androidx.compose.ui.graphics.lerp(color, Color.Black, if (C.dark) 0.48f else 0.18f)
    val bottom = androidx.compose.ui.graphics.lerp(color, Color(0xFF071226), if (C.dark) 0.76f else 0.32f)
    BoxWithConstraints(
        Modifier.weight(1f).fillMaxHeight().neonSurface(top, middle, bottom, color, 19.dp)
            .clickable(onClick = onClick).padding(10.dp),
    ) {
        val compact = maxWidth < 112.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(if (compact) 38.dp else 46.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, color = Color.White, fontSize = if (compact) 16.sp else 20.sp,
                lineHeight = if (compact) 18.sp else 22.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(sub, color = Color.White.copy(alpha = 0.85f), fontSize = if (compact) 11.sp else 13.sp,
                    lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun HomePage(onNav: (Page, Int?) -> Unit) {
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val fmStations by Fm.stations.collectAsStateWithLifecycle()
    val signedIn by AccountStore.signedIn.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("İnternet\nRadyo", "${favs.size} favori", Icons.Rounded.Radio, C.Blue) { onNav(Page.Radio, 0) }
            Tile("FM\nRadyo", if (fmStations.isEmpty()) "Cihazın radyosu" else "${fmStations.size} kanal", Icons.Rounded.CellTower, C.Orange) { onNav(Page.Radio, 1) }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Müzik", "USB ve dahili bellek", Icons.Rounded.MusicNote, C.Tints[0]) { onNav(Page.Music, null) }
            Tile("YT Music", if (signedIn) "Hesap bağlı" else "Giriş", Icons.Rounded.PlayCircleFilled, C.Acc) { onNav(Page.Yt, null) }
        }
    }
}

// ---------------------------------------------------------------- Radio

@Composable
fun RadioPage(vm: AracPlayer, mode: Int, onMode: (Int) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mode == 0) InternetPane(vm) else FmPane()
    }
}

@Composable
private fun InternetPane(vm: AracPlayer) {
    // Top 100 is the default view; favourites are one tap away.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    var top by remember { mutableStateOf<List<Radio.Station>?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val current by vm.currentSong.collectAsStateWithLifecycle()

    LaunchedEffect(tab, attempt) {
        if (tab != 0 && top == null) {
            failed = false
            runCatching { Radio.inCountry("TR", 100) }.onSuccess { top = it }.onFailure { failed = true }
        }
    }

    var category by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    SectionLayout(listOf("Favoriler", "Tüm Radyolar", "Kategoriler"), listOf(Icons.Rounded.Star, Icons.Rounded.List, Icons.Rounded.Tune), tab, { tab = it; category = ""; search = "" }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (tab == 0) "Favoriler" else if (tab == 1) "Top 100" else "Kategoriler", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconTap(Icons.Rounded.Search, C.Mut, 21.dp) { showSearch = !showSearch; if (!showSearch) search = "" }
        }
        if (showSearch) OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Radyo ara") })
        val tags = remember(top) { top.orEmpty().flatMap { it.tags }.map { it.trim() }.filter { it.isNotBlank() }.groupingBy { it.lowercase() }.eachCount().entries.sortedByDescending { it.value }.take(18).map { it.key } }
        if (tab == 2 && tags.isNotEmpty()) {
            ChipRow(listOf("Tümü") + tags, if (category.isEmpty()) 0 else tags.indexOf(category) + 1, { category = if (it == 0) "" else tags[it - 1] })
        }
        val base = if (tab == 0) favs else top
        val list = base?.filter { (category.isEmpty() || it.tags.any { tag -> tag.equals(category, true) }) && (search.isBlank() || it.name.contains(search, true)) }
        when {
            list == null && failed -> Column {
                Hint("Radyo listesi alınamadı. İnternet bağlantısını kontrol et.")
                Pill("Tekrar dene", C.Acc, Color.White) { attempt++ }
            }
            list == null -> Hint("Yükleniyor…")
            list.isEmpty() -> Hint("Henüz favori yok. Top 100 listesinden kalple ekleyebilirsin.")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(list, key = { i, st -> "$i:${st.uuid}" }) { i, st ->
                    val fav = favs.any { it.uuid == st.uuid }
                    ListRow(
                        cover = { Cover(st.favicon, 50.dp, 12.dp, Icons.Rounded.Radio, i) },
                        title = (if (tab == 1) "${i + 1}. " else "") + st.name,
                        sub = st.details.ifBlank { "Türkiye" },
                        selected = current?.videoId == st.id && !Fm.active.value,
                        onClick = {
                            Fm.release()
                            Radio.played(st)
                            vm.playAll(listOf(st.toSong()), 0, false, "Radyo")
                        },
                        trailing = {
                            IconTap(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else C.Mut) {
                                Radio.setFavourite(st, !fav)
                            }
                        },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun FmBadge(freq: Int, index: Int) {
    Box(
        Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(C.Orange),
        contentAlignment = Alignment.Center,
    ) { Text(Fm.format(freq), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun FmPane() {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val ok by Fm.available.collectAsStateWithLifecycle()
    val note by Fm.note.collectAsStateWithLifecycle()
    val stations by Fm.stations.collectAsStateWithLifecycle()
    val favs by Fm.favourites.collectAsStateWithLifecycle()
    val freq by Fm.freq.collectAsStateWithLifecycle()
    val active by Fm.active.collectAsStateWithLifecycle()
    val scanning by Fm.scanning.collectAsStateWithLifecycle()
    val rds by Fm.ps.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { if (ok == null) Fm.init(ctx) }

    when (ok) {
        null -> Hint("FM alıcı hazırlanıyor…")
        false -> Column {
            Hint("Bu cihazda FM alıcıya erişilemedi.")
            if (note.isNotBlank()) Hint(note)
            Pill("Tekrar dene", C.Acc, Color.White) { Fm.retry(ctx) }
        }
        true -> SectionLayout(listOf("Kayıtlı İstasyonlar", "Frekans Listesi", "Manuel Ayar"), listOf(Icons.Rounded.Star, Icons.Rounded.List, Icons.Rounded.Tune), tab, { tab = it }, footer = {
            Pill(if (scanning) "Taranıyor…" else "Tara", C.El, C.Focus) { Fm.scan() }
        }) {
            if (tab == 2) FmTuner() else {
            val list = if (tab == 1) stations else stations.filter { it.freq in favs }
            if (list.isEmpty()) {
                Hint(if (tab == 1) "Henüz kanal yok. Tara düğmesine basınca radyo kanalları bulunur ve kaydedilir." else "Henüz favori yok. Kanallardaki kalple ekleyebilirsin.")
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(list, key = { i, st -> "$i:${st.freq}" }) { i, st ->
                        val fav = st.freq in favs
                        val on = active && st.freq == freq
                        ListRow(
                            cover = { FmBadge(st.freq, i) },
                            title = st.name.ifBlank { if (on && rds.isNotBlank()) rds else "FM ${Fm.format(st.freq)}" },
                            sub = "FM · ${Fm.format(st.freq)} MHz",
                            selected = on,
                            onClick = { Fm.tuneAndPlay(st.freq) },
                            trailing = {
                                IconTap(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) C.Acc else C.Mut) {
                                    Fm.toggleFavourite(st.freq)
                                }
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun FmTuner() {
    val freq by Fm.freq.collectAsStateWithLifecycle()
    val stereo by Fm.stereo.collectAsStateWithLifecycle()
    val rds by Fm.ps.collectAsStateWithLifecycle()
    val lo = Fm.minFreq
    val hi = Fm.maxFreq.coerceAtLeast(lo + 1)
    Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (stereo) "STEREO" else "FM", color = C.Focus, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.Rounded.ChevronLeft, C.Text) { Fm.tuneAndPlay(freq - Fm.step) }
            Text(Fm.format(freq) + " MHz", color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            IconTap(Icons.Rounded.ChevronRight, C.Text) { Fm.tuneAndPlay(freq + Fm.step) }
        }
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            for (i in 0..80) {
                val x = size.width * i / 80f
                drawLine(C.Focus.copy(alpha = if (i % 5 == 0) 0.8f else 0.35f), Offset(x, size.height * if (i % 5 == 0) 0.1f else 0.45f), Offset(x, size.height), 1.dp.toPx())
            }
            val x = size.width * ((freq - lo).toFloat() / (hi - lo)).coerceIn(0f, 1f)
            drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(lo, 9000, 9500, 10000, 10500, hi).filter { it in lo..hi }.distinct().sorted().forEach { Text(Fm.format(it), color = C.Mut, fontSize = 11.sp) }
        }
        var draft by remember(freq) { mutableStateOf(freq.toFloat().coerceIn(lo.toFloat(), hi.toFloat())) }
        Slider(draft, { draft = it }, valueRange = lo.toFloat()..hi.toFloat(), onValueChangeFinished = {
            val step = Fm.step.coerceAtLeast(1)
            Fm.tuneAndPlay((draft / step).toInt() * step)
        })
        Text(rds.ifBlank { "Manuel frekans ayarı" }, color = C.Mut, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- Music

private fun audioPermission() =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudio(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED

@Composable
fun MusicPage(vm: AracPlayer) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasAudio(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var items by remember { mutableStateOf<List<LocalSources.Item>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var src by rememberSaveable { mutableIntStateOf(0) }
    val current by vm.currentSong.collectAsStateWithLifecycle()

    LaunchedEffect(granted, reload) {
        if (granted) items = withContext(Dispatchers.IO) { LocalSources.load(ctx) }
    }

    if (!granted) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Cihazdaki müziği listelemek için izin gerekli", color = C.Mut, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Pill("İzin ver", C.Acc) { launcher.launch(audioPermission()) }
        }
    } else {
        val all = items.orEmpty()
        val labels = listOf("Tümü") + all.map { LocalSources.label(it.volume) }.distinct()
        val sel = labels.getOrElse(src) { "Tümü" }
        val shown = remember(items, sel) { all.filter { sel == "Tümü" || LocalSources.label(it.volume) == sel } }
        val songs = remember(shown) { shown.map { it.song } }
        SectionLayout(listOf("Tüm Şarkılar", "Klasörler", "Çalma Listeleri"), listOf(Icons.Rounded.MusicNote, Icons.Rounded.Folder, Icons.Rounded.LibraryMusic), tab, { tab = it }) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(listOf("Tüm Şarkılar", "Klasörler", "Çalma Listeleri").getOrElse(tab) { "Müzik" }, color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                IconTap(Icons.Rounded.Refresh, C.Mut, 22.dp) { reload++ }
            }
            // The source: everything, the device's own storage, or a USB stick / card.
            ChipRow(labels, labels.indexOf(sel).coerceAtLeast(0), { src = it })
            when {
                items == null -> Hint("Müzikler taranıyor…")
                shown.isEmpty() -> Hint("Müzik bulunamadı. USB belleği taktıysan sağ üstteki yenile düğmesine bas.")
                tab == 0 -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(shown, key = { i, it -> "$i:${it.song.videoId}" }) { i, it ->
                        ListRow(
                            cover = { Cover(it.song.thumbnailUrl, 50.dp, 12.dp, Icons.Rounded.MusicNote, i) },
                            title = it.song.title,
                            sub = it.song.artist + (it.song.durationText?.let { d -> " · $d" } ?: ""),
                            selected = current?.videoId == it.song.videoId,
                            onClick = { vm.playAll(songs, i, false, "Müzik") },
                        )
                    }
                }
                tab == 2 -> LocalLists(vm)
                else -> {
                    val albums = remember(shown) { shown.groupBy { it.folder.ifBlank { "Diğer" } }.toList() }
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(albums, key = { i, a -> "$i:${a.first}" }) { i, a ->
                            val list = a.second.map { it.song }
                            ListRow(
                                cover = { Cover(list.first().thumbnailUrl, 50.dp, 12.dp, Icons.Rounded.LibraryMusic, i) },
                                title = a.first,
                                sub = "${list.first().artist} · ${list.size} parça",
                                selected = false,
                                onClick = { vm.playAll(list, 0, false, a.first) },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LocalLists(vm: AracPlayer) {
    val lists by LibraryStore.playlists.collectAsStateWithLifecycle()
    val local = lists.map { it to it.songs.filter { song -> LocalMusic.isLocal(song.videoId) }.map { song -> song.toSong() } }.filter { it.second.isNotEmpty() }
    if (local.isEmpty()) Hint("Yerel çalma listesi bulunamadı.")
    else LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(local, key = { _, item -> item.first.id }) { i, item ->
            ListRow(cover = { Cover(item.first.coverUrl, 44.dp, 10.dp, Icons.Rounded.LibraryMusic, i) }, title = item.first.name,
                sub = "${item.second.size} parça", selected = false, onClick = { vm.playAll(item.second, 0, false, item.first.name) })
        }
    }
}

// ---------------------------------------------------------------- YT Music

@Composable
fun DownloadButton(song: Song) {
    val ctx = LocalContext.current
    val entry by Downloads.entry(song.videoId).collectAsStateWithLifecycle(initialValue = Downloads.entryNow(song.videoId))
    val state = entry?.state
    val progress = entry?.progress ?: 0f
    when (state) {
        DownloadState.DONE -> Row(
            Modifier.clip(RoundedCornerShape(16.dp)).padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(Icons.Rounded.CheckCircle, null, tint = C.Grn, modifier = Modifier.size(20.dp))
            Text("Çevrimdışı", color = C.Grn, fontSize = 11.sp)
        }
        DownloadState.DOWNLOADING -> Text("%${(progress * 100).toInt()}", color = C.Mut, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
        DownloadState.QUEUED -> Text("Sırada", color = C.Mut, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
        DownloadState.FAILED -> IconTap(Icons.Rounded.Refresh, C.Orange) { Downloads.retry(ctx, song.videoId) }
        else -> IconTap(Icons.Rounded.Download, C.Mut) { Downloads.enqueue(ctx, song) }
    }
}

/** A playlist's offline state: a download button, its progress, or a tick when every song is saved. */
@Composable
private fun PlaylistDl(item: ShelfItem) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val map by PlaylistDownloads.map.collectAsStateWithLifecycle()
    val all by Downloads.entries.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    val id = item.browseId
    if (id != null) {
        val ids = map[id]
        when {
            ids != null && ids.isNotEmpty() -> {
                val done = ids.count { all[it]?.state == DownloadState.DONE && Downloads.fileFor(it) != null }
                if (done == ids.size) {
                    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = C.Grn, modifier = Modifier.size(26.dp))
                        Text("Çevrimdışı", color = C.Grn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    val progress = ids.sumOf { key ->
                        val e = all[key]
                        when {
                            e?.state == DownloadState.DONE && Downloads.fileFor(key) != null -> 1.0
                            e?.state == DownloadState.DOWNLOADING -> e.progress.coerceIn(0f, 1f).toDouble()
                            else -> 0.0
                        }
                    } / ids.size
                    val failed = ids.any { all[it]?.state == DownloadState.FAILED }
                    Text("%${(progress * 100).toInt()} · $done/${ids.size}", color = if (failed) C.Orange else C.Mut, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
                    if (failed) IconTap(Icons.Rounded.Refresh, C.Orange) { ids.forEach { Downloads.retry(ctx, it) } }
                }
            }
            busy -> Text("…", color = C.Mut, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 14.dp))
            else -> IconTap(Icons.Rounded.Download, C.Mut) {
                busy = true
                scope.launch {
                    PlaylistDownloads.download(ctx, id, item.title, item.subtitle, item.thumbnailUrl)
                    busy = false
                }
            }
        }
    }
}

@Composable
private fun SongList(vm: AracPlayer, songs: List<Song>, source: String, onPlay: () -> Unit = {}) {
    val current by vm.currentSong.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(songs, key = { i, s -> "$i:${s.videoId}" }) { i, s ->
            ListRow(
                cover = { Cover(Downloads.artFor(s.videoId)?.absolutePath ?: s.artworkAt(ROW_ART_PX), 50.dp, 12.dp, Icons.Rounded.MusicNote, i) },
                title = s.title,
                sub = s.artist,
                selected = current?.videoId == s.videoId,
                onClick = { vm.playAll(songs, i, false, source); onPlay() },
                trailing = { DownloadButton(s) },
            )
        }
    }
}

@Composable
fun YtPage(vm: AracPlayer, onLogin: () -> Unit, onPlay: () -> Unit = {}) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<ShelfItem?>(null) }
    BackHandler(open != null) { open = null }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val o = open
        if (o != null) {
            CollectionView(vm, o, onPlay) { open = null }
        } else {
            SectionLayout(listOf("İndirilenler", "Çalma Listeleri", "Geçmiş", "Öneriler"), listOf(Icons.Rounded.Download, Icons.Rounded.LibraryMusic, Icons.Rounded.History, Icons.Rounded.Home), tab, { tab = it }) {
                Column(Modifier.fillMaxSize()) {
                    when (tab) {
                        0 -> OfflineLibrary(vm, onPlay) { open = it }
                        1 -> PlaylistsList(onLogin) { open = it }
                        2 -> RecentList(vm, onPlay)
                        else -> RecommendedList(vm, onPlay) { open = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineLibrary(vm: AracPlayer, onPlay: () -> Unit, onOpen: (ShelfItem) -> Unit) {
    val all by Downloads.entries.collectAsStateWithLifecycle()
    val saved by DownloadedLists.lists.collectAsStateWithLifecycle()
    val legacy by PlaylistDownloads.map.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    ChipRow(listOf("Listeler", "Parçalar"), mode, { mode = it })
    if (mode == 0) {
        val lists = saved + legacy.filterKeys { id -> saved.none { it.id == id } }.map { (id, ids) ->
            DownloadedLists.Saved(id, "İndirilen liste", songIds = ids)
        }
        if (lists.isEmpty()) Hint("Henüz indirilmiş liste yok. Listelerim bölümünden indirebilirsin.")
        else LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(lists, key = { _, it -> it.id }) { i, list ->
                val item = ShelfItem(list.title, list.subtitle, list.thumbnailUrl, null, list.id)
                val done = list.songIds.count { all[it]?.state == DownloadState.DONE && Downloads.fileFor(it) != null }
                ListRow(
                    cover = { Cover(Downloads.artFor(list.songIds.firstOrNull().orEmpty())?.absolutePath ?: list.thumbnailUrl, 50.dp, 12.dp, Icons.Rounded.LibraryMusic, i) },
                    title = list.title, sub = "$done/${list.songIds.size} parça hazır",
                    selected = false, onClick = { onOpen(item) }, trailing = { PlaylistDl(item) },
                )
            }
        }
    } else {
        val songs = all.values.sortedByDescending { it.addedAt }.map { it.song.toSong() }
        if (songs.isEmpty()) Hint("Henüz indirilen parça yok.")
        else {
            val ready = songs.filter { Downloads.fileFor(it.videoId) != null }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(songs, key = { _, song -> song.videoId }) { i, song ->
                    ListRow(
                        cover = { Cover(Downloads.artFor(song.videoId)?.absolutePath ?: song.artworkAt(ROW_ART_PX), 50.dp, 12.dp, Icons.Rounded.MusicNote, i) },
                        title = song.title, sub = song.artist, selected = false,
                        onClick = { val index = ready.indexOfFirst { it.videoId == song.videoId }; if (index >= 0) { vm.playAll(ready, index, false, "İndirilenler"); onPlay() } },
                        trailing = { DownloadButton(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentList(vm: AracPlayer, onPlay: () -> Unit) {
    val records by History.records.collectAsStateWithLifecycle()
    val songs = remember(records) {
        History.recents(records, 60).filter { !Radio.isRadio(it.videoId) && !LocalMusic.isLocal(it.videoId) }.take(40)
    }
    if (songs.isEmpty()) Hint("Henüz dinlediğin şarkı yok.") else SongList(vm, songs, "Son çalınanlar", onPlay)
}

@Composable
private fun PlaylistsList(onLogin: () -> Unit, onOpen: (ShelfItem) -> Unit) {
    val signedIn by AccountStore.signedIn.collectAsStateWithLifecycle()
    var items by remember { mutableStateOf<List<ShelfItem>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(signedIn, attempt) {
        if (signedIn) {
            failed = false
            runCatching { MusicRepository.libraryPlaylists() }.onSuccess { items = it }.onFailure { failed = true }
        }
    }
    val list = items
    when {
        !signedIn -> Column {
            Hint("Çalma listelerini görmek için YouTube Music hesabınla giriş yap.")
            Pill("Giriş yap", C.Acc) { onLogin() }
        }
        list == null && failed -> Column {
            Hint("Listeler alınamadı.")
            Pill("Tekrar dene", C.Acc) { attempt++ }
        }
        list == null -> Hint("Yükleniyor…")
        list.isEmpty() -> Hint("Kayıtlı çalma listen yok.")
        else -> LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(list, key = { i, it -> "$i:${it.browseId ?: it.title}" }) { i, it ->
                ListRow(
                    cover = { Cover(it.thumbnailUrl, 50.dp, 12.dp, Icons.Rounded.LibraryMusic, i) },
                    title = it.title,
                    sub = it.subtitle,
                    selected = false,
                    onClick = { if (it.browseId != null) onOpen(it) },
                    trailing = { PlaylistDl(it) },
                )
            }
        }
    }
}

@Composable
private fun CollectionView(vm: AracPlayer, item: ShelfItem, onPlay: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var col by remember(item) { mutableStateOf<YtCollection?>(null) }
    var failed by remember(item) { mutableStateOf(false) }
    val all by Downloads.entries.collectAsStateWithLifecycle()
    val known by PlaylistDownloads.map.collectAsStateWithLifecycle()
    val lists by DownloadedLists.lists.collectAsStateWithLifecycle()
    val localIds = item.browseId?.let { id -> lists.firstOrNull { it.id == id }?.songIds ?: known[id] }
    LaunchedEffect(item, localIds) {
        val id = item.browseId
        if (id == null) failed = true
        else if (localIds == null) runCatching { MusicRepository.collection(id) }.onSuccess { col = it }.onFailure { failed = true }
    }
    val songs = if (localIds != null) localIds.mapNotNull { id -> all[id]?.takeIf { Downloads.fileFor(id) != null }?.song?.toSong() } else col?.songs.orEmpty()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill("‹  Geri", C.El, C.Acc) { onBack() }
        Text(item.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
        if (songs.isNotEmpty()) {
            val saved = item.browseId?.let { PlaylistDownloads.map.collectAsStateWithLifecycle().value[it] }
            Pill("Çal", C.Focus, Color.Black) { vm.playAll(songs, 0, false, item.title); onPlay() }
            if (saved == null) {
                Pill("İndir", C.El) {
                    songs.forEach { Downloads.enqueue(ctx, it) }
                    item.browseId?.let { PlaylistDownloads.remember(it, songs.map { s -> s.videoId }, item.title, item.subtitle, item.thumbnailUrl) }
                }
            } else {
                Pill("Sil", C.El, C.Live) { item.browseId?.let { PlaylistDownloads.forget(ctx, it) } }
            }
        }
    }
    when {
        localIds != null && songs.isEmpty() -> Hint("Henüz tamamlanan parça yok.")
        col == null && localIds == null && failed -> Hint("Liste açılamadı.")
        col == null && localIds == null -> Hint("Yükleniyor…")
        songs.isEmpty() -> Hint("Bu listede şarkı yok.")
        else -> SongList(vm, songs, item.title, onPlay)
    }
}

@Composable
private fun RecommendedList(vm: AracPlayer, onPlay: () -> Unit, onOpen: (ShelfItem) -> Unit) {
    var shelves by remember { mutableStateOf<List<HomeShelf>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val current by vm.currentSong.collectAsStateWithLifecycle()
    LaunchedEffect(attempt) {
        failed = false
        runCatching { MusicRepository.home() }.onSuccess { shelves = it }.onFailure { failed = true }
    }
    val list = shelves
    when {
        list == null && failed -> Column {
            Hint("Öneriler alınamadı. İnternet bağlantısını kontrol et.")
            Pill("Tekrar dene", C.Acc) { attempt++ }
        }
        list == null -> Hint("Yükleniyor…")
        list.isEmpty() -> Hint("Şu an öneri yok.")
        else -> LazyColumn(Modifier.fillMaxSize()) {
            list.take(10).forEachIndexed { si, shelf ->
                val songs = shelf.items.filter { it.videoId != null }.map {
                    Song(videoId = it.videoId!!, title = it.title, artist = it.subtitle, thumbnailUrl = it.thumbnailUrl)
                }
                item(key = "h$si") {
                    Text(shelf.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp))
                }
                item(key = "cards$si") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                shelf.items.take(8).forEachIndexed { j, entry ->
                    val song = songs.firstOrNull { it.videoId == entry.videoId }
                    Column(Modifier.size(width = 122.dp, height = 152.dp).clip(RoundedCornerShape(12.dp)).background(C.El).clickable {
                        if (song != null) { vm.playAll(songs, songs.indexOf(song), false, shelf.title); onPlay() }
                        else if (entry.browseId != null) onOpen(entry)
                    }.padding(5.dp)) {
                        Cover(entry.thumbnailUrl.artworkAt(480), 112.dp, 9.dp, Icons.Rounded.MusicNote, j)
                        Text(entry.title, color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Settings

@Composable
fun SettingsPage(onLogin: () -> Unit) {
    val ctx = LocalContext.current
    val signedIn by AccountStore.signedIn.collectAsStateWithLifecycle()
    val account by AccountStore.account.collectAsStateWithLifecycle()
    val lib by AppSettings.library.collectAsStateWithLifecycle()
    val playback by AppSettings.playback.collectAsStateWithLifecycle()
    val fmOk by Fm.available.collectAsStateWithLifecycle()
    val fmNote by Fm.note.collectAsStateWithLifecycle()
    val fmLog by Fm.log.collectAsStateWithLifecycle()
    var diag by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Görünüm", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Segmented(listOf("Otomatik", "Açık", "Koyu"), Theme.mode, { Theme.set(it) })
        Text("Otomatik: cihazın gece / gündüz modunu izler.", color = C.Mut, fontSize = 13.sp)

        Spacer(Modifier.height(6.dp))
        Text("YouTube Music hesabı", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (signedIn) {
            Text(account?.name ?: "Bağlı", color = C.Text, fontSize = 15.sp)
            account?.email?.takeIf { it.isNotBlank() }?.let { Text(it, color = C.Mut, fontSize = 13.sp) }
            Pill("Çıkış yap", C.El) { AccountStore.signOut() }
        } else {
            Text("Giriş yapınca listelerin ve beğendiklerin burada görünür.", color = C.Mut, fontSize = 14.sp)
            Pill("Giriş yap", C.Acc, Color.White) { onLogin() }
        }

        Spacer(Modifier.height(6.dp))
        Text("Ses kalitesi", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        val qualities = listOf(AudioQuality.LOW, AudioQuality.NORMAL, AudioQuality.HIGH, AudioQuality.MAX)
        val labels = listOf("Düşük", "Normal", "Yüksek", "Maksimum")
        Text("Wi-Fi oynatma", color = C.Text, fontSize = 14.sp)
        Segmented(labels, qualities.indexOf(playback.wifiQuality), { i -> AppSettings.updatePlayback { it.copy(wifiQuality = qualities[i]) } })
        Text("Mobil veri oynatma", color = C.Text, fontSize = 14.sp)
        Segmented(labels, qualities.indexOf(playback.mobileQuality), { i -> AppSettings.updatePlayback { it.copy(mobileQuality = qualities[i]) } })
        Text("Maksimum: erişilebilen en yüksek kaynak kalitesi. YouTube sesi kayıplıdır.", color = C.Mut, fontSize = 13.sp)
        Text("Çevrimdışı indirme", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("İndirilen şarkılar uygulamanın içinde saklanır.", color = C.Mut, fontSize = 13.sp)
        Segmented(
            listOf("Sadece Wi-Fi", "Mobil veri de"),
            if (lib.downloadWifiOnly) 0 else 1,
            { i -> AppSettings.updateLibrary { it.copy(downloadWifiOnly = i == 0) } },
        )
        Segmented(
            labels,
            qualities.indexOf(lib.downloadQuality),
            { i -> AppSettings.updateLibrary { it.copy(downloadQuality = qualities[i]) } },
        )

        Spacer(Modifier.height(6.dp))
        Text("FM radyo", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            when (fmOk) {
                true -> "FM alıcıya bağlandı."
                false -> "FM alıcıya erişilemedi: $fmNote"
                null -> "FM alıcı henüz denenmedi."
            },
            color = C.Mut, fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Bağlantıyı dene", C.El) { Fm.retry(ctx) }
            Pill(if (diag) "Günlüğü gizle" else "Tanılama günlüğü", C.El) { diag = !diag }
        }
        if (diag) {
            SelectionContainer {
                Text(
                    if (fmLog.isEmpty()) "(henüz mesaj yok)" else fmLog.takeLast(25).joinToString("\n"),
                    color = C.Mut, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}
