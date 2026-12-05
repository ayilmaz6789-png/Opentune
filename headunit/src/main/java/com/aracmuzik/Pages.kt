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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opentune.data.Collection as YtCollection
import com.opentune.data.MusicRepository
import com.opentune.data.account.AccountStore
import com.opentune.data.download.DownloadState
import com.opentune.data.download.Downloads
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun Hint(text: String) {
    Text(text, color = C.Mut, fontSize = 14.sp, modifier = Modifier.padding(8.dp))
}

// ---------------------------------------------------------------- Home

@Composable
private fun RowScope.Tile(title: String, sub: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(color).clickable(onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(36.dp))
        Column {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
}

@Composable
fun HomePage(onNav: (Page) -> Unit) {
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    val signedIn by AccountStore.signedIn.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("İnternet radyo", "${favs.size} favori", Icons.Rounded.Radio, C.Blue) { onNav(Page.Radio) }
            Tile("Müzik", "USB ve dahili bellek", Icons.Rounded.MusicNote, C.Tints[0]) { onNav(Page.Music) }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("YT Music", if (signedIn) "Hesap bağlı" else "Giriş yapılmadı", Icons.Rounded.LibraryMusic, C.Acc) { onNav(Page.Yt) }
            Tile("Ayarlar", "Hesap ve indirme", Icons.Rounded.Settings, C.Seg) { onNav(Page.Settings) }
        }
    }
}

// ---------------------------------------------------------------- Radio

@Composable
fun RadioPage(vm: AracPlayer) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val favs by Radio.favourites.collectAsStateWithLifecycle()
    var top by remember { mutableStateOf<List<Radio.Station>?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val current by vm.currentSong.collectAsStateWithLifecycle()

    LaunchedEffect(tab, attempt) {
        if (tab == 1 && top == null) {
            failed = false
            runCatching { Radio.inCountry("TR", 100) }.onSuccess { top = it }.onFailure { failed = true }
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipRow(listOf("Favoriler", "Top 100"), tab, { tab = it })
        val list = if (tab == 0) favs else top
        when {
            list == null && failed -> Column {
                Hint("Radyo listesi alınamadı. İnternet bağlantısını kontrol et.")
                Pill("Tekrar dene", C.Acc) { attempt++ }
            }
            list == null -> Hint("Yükleniyor…")
            list.isEmpty() -> Hint("Henüz favori yok. Top 100 listesinden kalple ekleyebilirsin.")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(list, key = { i, st -> "$i:${st.uuid}" }) { i, st ->
                    val fav = favs.any { it.uuid == st.uuid }
                    ListRow(
                        cover = { Cover(st.favicon, 44.dp, 10.dp, Icons.Rounded.Radio, i) },
                        title = (if (tab == 1) "${i + 1}. " else "") + st.name,
                        sub = st.details.ifBlank { "Türkiye" },
                        selected = current?.videoId == st.id,
                        onClick = {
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
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(listOf("Parçalar", "Albümler"), tab, { tab = it }) {
                Pill(sel, C.El, C.Blue) { src = (src + 1) % labels.size }
                IconTap(Icons.Rounded.Refresh, C.Mut) { reload++ }
            }
            when {
                items == null -> Hint("Müzikler taranıyor…")
                shown.isEmpty() -> Hint("Müzik bulunamadı. USB belleği taktıysan sağ üstteki yenile düğmesine bas.")
                tab == 0 -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(shown, key = { i, it -> "$i:${it.song.videoId}" }) { i, it ->
                        ListRow(
                            cover = { Cover(it.song.thumbnailUrl, 44.dp, 10.dp, Icons.Rounded.MusicNote, i) },
                            title = it.song.title,
                            sub = it.song.artist + (it.song.durationText?.let { d -> " · $d" } ?: ""),
                            selected = current?.videoId == it.song.videoId,
                            onClick = { vm.playAll(songs, i, false, "Müzik") },
                        )
                    }
                }
                else -> {
                    val albums = remember(shown) { shown.groupBy { it.album.ifBlank { "Bilinmeyen albüm" } }.toList() }
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(albums, key = { i, a -> "$i:${a.first}" }) { i, a ->
                            val list = a.second.map { it.song }
                            ListRow(
                                cover = { Cover(list.first().thumbnailUrl, 44.dp, 10.dp, Icons.Rounded.Album, i) },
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

// ---------------------------------------------------------------- YT Music

@Composable
fun DownloadButton(song: Song) {
    val ctx = LocalContext.current
    val all by Downloads.entries.collectAsStateWithLifecycle()
    val entry = all[song.videoId]
    val state = entry?.state
    val progress = entry?.progress ?: 0f
    when (state) {
        DownloadState.DONE -> Row(
            Modifier.clip(RoundedCornerShape(16.dp)).clickable { Downloads.remove(ctx, song.videoId) }.padding(horizontal = 8.dp, vertical = 12.dp),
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

@Composable
private fun SongList(vm: AracPlayer, songs: List<Song>, source: String) {
    val current by vm.currentSong.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(songs, key = { i, s -> "$i:${s.videoId}" }) { i, s ->
            ListRow(
                cover = { Cover(s.artworkAt(ROW_ART_PX), 44.dp, 10.dp, Icons.Rounded.MusicNote, i) },
                title = s.title,
                sub = s.artist,
                selected = current?.videoId == s.videoId,
                onClick = { vm.playAll(songs, i, false, source) },
                trailing = { DownloadButton(s) },
            )
        }
    }
}

@Composable
fun YtPage(vm: AracPlayer, onLogin: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<ShelfItem?>(null) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val o = open
        if (o != null) {
            CollectionView(vm, o) { open = null }
        } else {
            ChipRow(listOf("Son çalınanlar", "Listelerim", "Öneriler"), tab, { tab = it })
            when (tab) {
                0 -> RecentList(vm)
                1 -> PlaylistsList(onLogin) { open = it }
                else -> RecommendedList(vm) { open = it }
            }
        }
    }
}

@Composable
private fun RecentList(vm: AracPlayer) {
    val records by History.records.collectAsStateWithLifecycle()
    val songs = remember(records) {
        History.recents(records, 60).filter { !Radio.isRadio(it.videoId) && !LocalMusic.isLocal(it.videoId) }.take(40)
    }
    if (songs.isEmpty()) Hint("Henüz dinlediğin şarkı yok.") else SongList(vm, songs, "Son çalınanlar")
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
                    cover = { Cover(it.thumbnailUrl, 44.dp, 10.dp, Icons.Rounded.LibraryMusic, i) },
                    title = it.title,
                    sub = it.subtitle,
                    selected = false,
                    onClick = { if (it.browseId != null) onOpen(it) },
                )
            }
        }
    }
}

@Composable
private fun CollectionView(vm: AracPlayer, item: ShelfItem, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var col by remember(item) { mutableStateOf<YtCollection?>(null) }
    var failed by remember(item) { mutableStateOf(false) }
    LaunchedEffect(item) {
        val id = item.browseId
        if (id == null) failed = true
        else runCatching { MusicRepository.collection(id) }.onSuccess { col = it }.onFailure { failed = true }
    }
    val songs = col?.songs.orEmpty()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill("‹  Geri", C.El, C.Acc) { onBack() }
        Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
        if (songs.isNotEmpty()) {
            Pill("Çal", C.Acc) { vm.playAll(songs, 0, false, item.title) }
            Pill("İndir", C.El) { songs.forEach { Downloads.enqueue(ctx, it) } }
        }
    }
    when {
        col == null && failed -> Hint("Liste açılamadı.")
        col == null -> Hint("Yükleniyor…")
        songs.isEmpty() -> Hint("Bu listede şarkı yok.")
        else -> SongList(vm, songs, item.title)
    }
}

@Composable
private fun RecommendedList(vm: AracPlayer, onOpen: (ShelfItem) -> Unit) {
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
                    Text(shelf.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp))
                }
                itemsIndexed(shelf.items.take(8), key = { j, _ -> "i$si:$j" }) { j, entry ->
                    val song = songs.firstOrNull { it.videoId == entry.videoId }
                    ListRow(
                        cover = { Cover(entry.thumbnailUrl, 44.dp, 10.dp, Icons.Rounded.MusicNote, j) },
                        title = entry.title,
                        sub = entry.subtitle,
                        selected = song != null && current?.videoId == song.videoId,
                        onClick = {
                            if (song != null) vm.playAll(songs, songs.indexOf(song), false, shelf.title)
                            else if (entry.browseId != null) onOpen(entry)
                        },
                        trailing = { if (song != null) DownloadButton(song) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Settings

@Composable
fun SettingsPage(onLogin: () -> Unit) {
    val signedIn by AccountStore.signedIn.collectAsStateWithLifecycle()
    val account by AccountStore.account.collectAsStateWithLifecycle()
    val lib by AppSettings.library.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("YouTube Music hesabı", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (signedIn) {
            Text(account?.name ?: "Bağlı", color = Color.White, fontSize = 14.sp)
            account?.email?.takeIf { it.isNotBlank() }?.let { Text(it, color = C.Mut, fontSize = 12.sp) }
            Pill("Çıkış yap", C.El) { AccountStore.signOut() }
        } else {
            Text("Giriş yapınca listelerin ve beğendiklerin burada görünür.", color = C.Mut, fontSize = 13.sp)
            Pill("Giriş yap", C.Acc) { onLogin() }
        }
        Spacer(Modifier.height(6.dp))
        Text("Çevrimdışı indirme", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("İndirilen şarkılar uygulamanın içinde saklanır.", color = C.Mut, fontSize = 12.sp)
        Segmented(
            listOf("Sadece Wi-Fi", "Mobil veri de"),
            if (lib.downloadWifiOnly) 0 else 1,
            { i -> AppSettings.updateLibrary { it.copy(downloadWifiOnly = i == 0) } },
        )
        Segmented(
            listOf("Normal", "Yüksek"),
            if (lib.downloadQuality == AudioQuality.NORMAL) 0 else 1,
            { i -> AppSettings.updateLibrary { it.copy(downloadQuality = if (i == 0) AudioQuality.NORMAL else AudioQuality.HIGH) } },
        )
    }
}
