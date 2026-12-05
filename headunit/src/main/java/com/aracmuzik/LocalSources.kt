package com.aracmuzik

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import com.opentune.data.model.Song

/** Repairs titles whose UTF-8 bytes were read as Latin-1 / Windows-1252 (e.g. "UÃ§urumlar"). */
fun fixMojibake(s: String): String {
    if (s.none { it == 'Ã' || it == 'Ä' || it == 'Å' }) return s
    for (cs in listOf(java.nio.charset.Charset.forName("windows-1252"), Charsets.ISO_8859_1)) {
        val bytes = s.toByteArray(cs)
        if (!s.contains('?') && bytes.any { it == '?'.code.toByte() }) continue
        val out = String(bytes, Charsets.UTF_8)
        if (!out.contains('\uFFFD')) return out
    }
    return s
}

/** Music files on the device, read per storage volume so USB sticks and cards can be told apart. */
object LocalSources {
    class Item(val song: Song, val volume: String, val album: String, val folder: String)

    fun label(volume: String) = if (volume == "external_primary" || volume == "external") "Dahili" else "USB / Kart"

    fun load(ctx: Context): List<Item> {
        val volumes: Set<String> = if (Build.VERSION.SDK_INT >= 29) {
            runCatching { MediaStore.getExternalVolumeNames(ctx) }.getOrDefault(setOf("external"))
        } else setOf("external")
        val art = "content://media/external/audio/albumart".toUri()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA,
        )
        val out = ArrayList<Item>()
        for (v in volumes) {
            val uri = runCatching { MediaStore.Audio.Media.getContentUri(v) }.getOrNull() ?: continue
            val cursor = runCatching {
                ctx.contentResolver.query(
                    uri, projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 30000",
                    null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE",
                )
            }.getOrNull() ?: continue
            cursor.use { c ->
                while (c.moveToNext()) {
                    val album = fixMojibake(c.getString(3).orEmpty())
                    val artist = c.getString(2)?.takeUnless { it == "<unknown>" }?.let { fixMojibake(it) } ?: "Bilinmeyen sanatçı"
                    out += Item(
                        Song(
                            videoId = "local:${c.getLong(0)}",
                            title = fixMojibake(c.getString(1).orEmpty()),
                            artist = artist,
                            thumbnailUrl = ContentUris.withAppendedId(art, c.getLong(4)).toString(),
                            durationText = formatMs(c.getLong(5)),
                            albumName = album,
                        ),
                        v, album, c.getString(6)?.let { if (Build.VERSION.SDK_INT >= 29) it.trimEnd('/') else java.io.File(it).parent.orEmpty() }.orEmpty(),
                    )
                }
            }
        }
        return out
    }
}
