package com.aracmuzik

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import com.opentune.data.model.Song

/** Music files on the device, read per storage volume so USB sticks and cards can be told apart. */
object LocalSources {
    class Item(val song: Song, val volume: String, val album: String)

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
                    val album = c.getString(3).orEmpty()
                    val artist = c.getString(2)?.takeUnless { it == "<unknown>" } ?: "Bilinmeyen sanatçı"
                    out += Item(
                        Song(
                            videoId = "local:${c.getLong(0)}",
                            title = c.getString(1).orEmpty(),
                            artist = artist,
                            thumbnailUrl = ContentUris.withAppendedId(art, c.getLong(4)).toString(),
                            durationText = formatMs(c.getLong(5)),
                            albumName = album,
                        ),
                        v, album,
                    )
                }
            }
        }
        return out
    }
}
