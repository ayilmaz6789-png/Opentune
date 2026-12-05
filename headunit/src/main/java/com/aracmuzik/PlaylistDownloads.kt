package com.aracmuzik

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.opentune.data.MusicRepository
import com.opentune.data.download.Downloads
import com.opentune.data.download.DownloadedLists
import com.opentune.data.model.Song

/**
 * Remembers which playlists were sent to Downloads, so a playlist can show "all songs offline"
 * (a tick) instead of only per-song state.
 */
object PlaylistDownloads {
    private var prefs: SharedPreferences? = null
    private val _map = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val map: StateFlow<Map<String, List<String>>> = _map

    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("playlist_downloads", Context.MODE_PRIVATE)
        prefs = p
        _map.value = p.all.mapNotNull { (k, v) ->
            (v as? String)?.let { k to it.split(',').filter { id -> id.isNotBlank() } }
        }.toMap()
    }

    /** Queues every song of the playlist and remembers the list. */
    suspend fun download(ctx: Context, browseId: String, title: String, subtitle: String, art: String?): Boolean {
        val songs: List<Song> = runCatching { MusicRepository.collection(browseId).songs }.getOrNull().orEmpty()
        if (songs.isEmpty()) return false
        songs.forEach { Downloads.enqueue(ctx, it) }
        remember(browseId, songs.map { it.videoId }, title, subtitle, art)
        return true
    }

    fun remember(browseId: String, ids: List<String>, title: String, subtitle: String, art: String?) {
        DownloadedLists.save(browseId, title, subtitle, art, ids)
        prefs?.edit()?.putString(browseId, ids.joinToString(","))?.apply()
        _map.value = _map.value + (browseId to ids)
    }

    fun forget(ctx: Context, browseId: String) {
        _map.value[browseId]?.forEach { Downloads.remove(ctx, it) }
        DownloadedLists.remove(browseId)
        prefs?.edit()?.remove(browseId)?.apply()
        _map.value = _map.value - browseId
    }
}
