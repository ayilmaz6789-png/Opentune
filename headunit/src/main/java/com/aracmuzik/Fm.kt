package com.aracmuzik

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.lang.reflect.Method
import java.util.Locale

/**
 * The head unit's own FM tuner (QN8035), reached the way the unit's stock radio app does it:
 * Topway firmware ships android.tw.john.TWUtil, a message channel to the MCU that owns the
 * tuner and the audio switch. The class only exists on the unit, so everything goes through
 * reflection; on any other device [available] simply turns false.
 *
 * Frequencies are in units of 10 kHz (9850 = 98.5 MHz), like the MCU reports them.
 */
object Fm {
    data class Station(val freq: Int, val name: String)

    private const val PREFS = "fm"
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var util: Any? = null
    private var write2: Method? = null
    private var write3: Method? = null
    private var prefs: SharedPreferences? = null
    private var statusA = 0
    private var scanJob: Job? = null

    /** Set by the UI: pauses the media player when the radio takes over the speakers. */
    var pausePlayer: (() -> Unit)? = null

    private val _available = MutableStateFlow<Boolean?>(null)
    val available: StateFlow<Boolean?> = _available
    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note
    private val _active = MutableStateFlow(false)
    /** The radio is the current source (its card is shown). */
    val active: StateFlow<Boolean> = _active
    private val _audioOn = MutableStateFlow(false)
    /** The radio is actually playing (not muted). */
    val audioOn: StateFlow<Boolean> = _audioOn
    private val _freq = MutableStateFlow(9850)
    val freq: StateFlow<Int> = _freq
    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name
    private val _ps = MutableStateFlow("")
    val ps: StateFlow<String> = _ps
    private val _rt = MutableStateFlow("")
    val rt: StateFlow<String> = _rt
    private val _pty = MutableStateFlow(0)
    val pty: StateFlow<Int> = _pty
    private val _stereo = MutableStateFlow(false)
    val stereo: StateFlow<Boolean> = _stereo
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning
    private val _stations = MutableStateFlow<List<Station>>(emptyList())
    val stations: StateFlow<List<Station>> = _stations
    private val _favs = MutableStateFlow<Set<Int>>(emptySet())
    val favourites: StateFlow<Set<Int>> = _favs
    private val _log = MutableStateFlow<List<String>>(emptyList())
    /** The last raw messages from the MCU, for the diagnostics screen. */
    val log: StateFlow<List<String>> = _log

    var minFreq = 8750
    var maxFreq = 10800
    var step = 10

    val ptyNames = listOf(
        "Yok", "Haber", "Güncel", "Bilgi", "Spor", "Eğitim", "Drama", "Kültür", "Bilim", "Çeşitli", "Pop", "Rock",
        "Hafif müzik", "Hafif klasik", "Klasik", "Diğer müzik", "Hava durumu", "Finans", "Çocuk", "Toplum", "Din",
        "Dinleyici", "Seyahat", "Boş zaman", "Caz", "Country", "Ulusal müzik", "Nostalji", "Halk müziği", "Belgesel",
        "Test", "Alarm",
    )

    fun format(freq: Int): String = String.format(Locale.US, "%.1f", freq / 100.0)

    private class Msgs(looper: Looper) : Handler(looper) {
        override fun handleMessage(m: Message) = onMessage(m)
    }

    private val handler by lazy { Msgs(Looper.getMainLooper()) }

    private fun note(text: String) {
        _log.value = (_log.value + text).takeLast(60)
    }

    private fun w(a: Int, b: Int) {
        runCatching { write2?.invoke(util, a, b) }.onFailure { note("write($a,$b) hata: ${it.cause ?: it}") }
    }

    private fun w(a: Int, b: Int, c: Int) {
        runCatching { write3?.invoke(util, a, b, c) }.onFailure { note("write($a,$b,$c) hata: ${it.cause ?: it}") }
    }

    /** Opens the channel to the tuner. Returns false (with [note] explaining) when it is not there. */
    fun init(ctx: Context): Boolean {
        if (util != null) return true
        prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        loadSaved()
        return try {
            val cls = Class.forName("android.tw.john.TWUtil")
            val u = cls.getConstructor(Integer.TYPE).newInstance(1)
            val ints = cls.methods.filter { m -> m.name == "write" && m.parameterTypes.all { it == Integer.TYPE } }
            write2 = ints.firstOrNull { it.parameterTypes.size == 2 }
            write3 = ints.firstOrNull { it.parameterTypes.size == 3 }
            if (write2 == null || write3 == null) error("write() bulunamadı")
            val sequence = shortArrayOf(265, 513, 769, 1025, 1026, 1028, 1029, 1030)
            val opened = cls.getMethod("open", ShortArray::class.java).invoke(u, sequence) as Int
            if (opened != 0) error("open() sonucu $opened")
            cls.getMethod("start").invoke(u)
            cls.getMethod("addHandler", String::class.java, Handler::class.java).invoke(u, "aracmuzik", handler)
            util = u
            w(265, 255); w(769, 255); w(1030, 0); w(1025, 255); w(1028, 255); w(1029, 255)
            w(1030, 1)
            _available.value = true
            _note.value = ""
            true
        } catch (t: Throwable) {
            _available.value = false
            _note.value = "${(t.cause ?: t).javaClass.simpleName}: ${(t.cause ?: t).message}"
            note("init başarısız: ${_note.value}")
            false
        }
    }

    fun retry(ctx: Context) {
        util = null
        _available.value = null
        init(ctx)
    }

    /** The radio takes the speakers; the media player steps aside. */
    fun start() {
        if (util == null) return
        pausePlayer?.invoke()
        w(769, 192, 1)
        w(40465, 192, 1)
        _audioOn.value = true
        _active.value = true
    }

    /** The radio lets go of the speakers (the card stays until another source starts). */
    fun mute() {
        if (util == null) return
        w(769, 192, 0)
        w(40465, 192, 129)
        _audioOn.value = false
    }

    /** Another source (the media player) is taking over: drop the radio completely. */
    fun release() {
        scanJob?.cancel()
        _scanning.value = false
        if (_audioOn.value) mute()
        _active.value = false
    }

    fun toggle() { if (_audioOn.value) mute() else start() }

    fun shutdown() {
        scanJob?.cancel()
        runCatching {
            if (_audioOn.value) mute()
            val cls = util?.javaClass
            cls?.getMethod("stop")?.invoke(util)
            cls?.getMethod("close")?.invoke(util)
        }
        util = null
        _active.value = false
        _audioOn.value = false
        _available.value = null
    }

    fun tune(f: Int) {
        if (util == null) return
        val v = f.coerceIn(minFreq, maxFreq)
        _freq.value = v
        _name.value = _stations.value.firstOrNull { it.freq == v }?.name.orEmpty()
        _ps.value = ""
        _rt.value = ""
        w(1026, 255, v)
    }

    fun tuneAndPlay(f: Int) {
        if (!_audioOn.value) start()
        tune(f)
    }

    fun nudge(direction: Int) = tune(_freq.value + direction * step)

    fun seek(next: Boolean) {
        if (!_audioOn.value) start()
        w(1025, 1, if (next) 0 else 1)
    }

    fun toggleFavourite(f: Int) {
        _favs.value = if (f in _favs.value) _favs.value - f else _favs.value + f
        save()
    }

    /** Walks the band with seek-next and keeps up to 20 stations. */
    fun scan() {
        if (util == null || scanJob?.isActive == true) return
        scanJob = scope.launch {
            _scanning.value = true
            try {
                if (!_audioOn.value) start()
                val found = ArrayList<Station>()
                tune(minFreq)
                delay(700)
                var last = minFreq
                var tries = 0
                while (tries < 60 && found.size < 20) {
                    tries++
                    val f = seekNext() ?: break
                    if (f <= last) break
                    last = f
                    if (found.none { it.freq == f }) {
                        found += Station(f, _stations.value.firstOrNull { s -> s.freq == f }?.name.orEmpty())
                    }
                }
                if (found.isNotEmpty()) {
                    _stations.value = found.sortedBy { it.freq }
                    save()
                    tune(_stations.value.first().freq)
                }
            } finally {
                _scanning.value = false
            }
        }
    }

    /** One seek-next; returns the new frequency, or null when nothing came back. */
    private suspend fun seekNext(): Int? {
        val before = _freq.value
        w(1025, 1, 0)
        var seen = before
        var changed = false
        var stableSince = System.currentTimeMillis()
        val deadline = System.currentTimeMillis() + 9000
        while (System.currentTimeMillis() < deadline) {
            delay(120)
            val f = _freq.value
            val now = System.currentTimeMillis()
            if (f != seen) { seen = f; stableSince = now; changed = true }
            val seeking = (statusA and 0x40) != 0
            if (changed && !seeking && now - stableSince > 500) return f
            if (changed && now - stableSince > 1500) return f
        }
        return if (changed) seen else null
    }

    private fun onMessage(m: Message) {
        val obj = m.obj
        if (m.what != 265) note("${m.what} / ${m.arg1} / ${m.arg2}" + (obj?.let { " / " + (if (it is ByteArray) it.joinToString(",") else it.toString()) } ?: ""))
        when (m.what) {
            769 -> if (m.arg1 != 1 && _audioOn.value && m.arg1 == 0) { /* focus taken away by the system */ }
            1025 -> when (m.arg1) {
                0 -> {
                    statusA = m.arg2
                    _stereo.value = (statusA and 0x10) != 0
                }
                2 -> {
                    if (m.arg2 in 5000..20000) _freq.value = m.arg2
                    val n = obj?.toString()?.trim().orEmpty()
                    if (n.isNotEmpty()) _name.value = n
                }
                3 -> _pty.value = m.arg2
            }
            1028 -> {
                (obj as? String)?.trim()?.let { if (it.isNotEmpty()) _ps.value = it }
                _pty.value = 0xFF and m.arg2
            }
            1029 -> (obj as? String)?.trim()?.let { _rt.value = it }
            1030 -> when (m.arg1) {
                1 -> if (m.arg2 in 5000..20000) maxFreq = m.arg2
                2 -> if (m.arg2 in 5000..20000) minFreq = m.arg2
                5 -> if (m.arg2 in 1..100) step = m.arg2
            }
        }
    }

    // ------------------------------------------------------------ saved stations

    private fun loadSaved() {
        val p = prefs ?: return
        _stations.value = p.getString("stations", "").orEmpty().split(';').mapNotNull { s ->
            val parts = s.split('|')
            parts.getOrNull(0)?.toIntOrNull()?.let { Station(it, parts.getOrNull(1).orEmpty()) }
        }
        _favs.value = p.getString("favs", "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()
        p.getInt("last", 0).takeIf { it in 5000..20000 }?.let { _freq.value = it }
    }

    private fun save() {
        prefs?.edit()
            ?.putString("stations", _stations.value.joinToString(";") { "${it.freq}|${it.name.replace(';', ' ').replace('|', ' ')}" })
            ?.putString("favs", _favs.value.joinToString(","))
            ?.putInt("last", _freq.value)
            ?.apply()
    }
}
