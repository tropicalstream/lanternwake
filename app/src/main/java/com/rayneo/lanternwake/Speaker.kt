package com.rayneo.lanternwake

import android.content.Context
import android.media.*
import android.os.Process
import android.util.Log
import kotlin.math.*

/** Streams the mixer and answers one question exactly: which output frame is being heard right now? */
class Speaker(context: Context, private val mix: Mixer) {
    private val am = context.getSystemService(AudioManager::class.java); private val attr = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    @Volatile var load = 0f; private set
    val gaps get() = try { track?.underrunCount ?: 0 } catch (_: IllegalStateException) { 0 }
    private var track: AudioTrack? = null; private var thread: Thread? = null; @Volatile private var run = false; @Volatile private var base = 0L; @Volatile private var duck = 1f
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attr).setOnAudioFocusChangeListener { c -> when (c) { AudioManager.AUDIOFOCUS_GAIN -> { duck = 1f; mix.pause(false) }; AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> duck = .3f; else -> mix.pause(true) }; try { track?.setVolume(duck) } catch (_: IllegalStateException) { } }.build()
    fun start() {
        if (run) return; val sr = mix.sr; val min = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val t = AudioTrack.Builder().setAudioAttributes(attr).setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(max(min, 4 * DEPTH)).setTransferMode(AudioTrack.MODE_STREAM).build()
        track = t; base = mix.frame; anchorN = 0L; lastAsk = 0L; run = true; if (am.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_FAILED) mix.pause(false)
        thread = Thread({ Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO); val n = 480; val f = FloatArray(n * 2); val s = ShortArray(n * 2)
            try { t.play(); while (run) { val t0 = System.nanoTime(); mix.render(f, n); load += ((System.nanoTime() - t0) * 1e-9f * mix.sr / n - load) * .02f; for (i in s.indices) s[i] = (f[i].coerceIn(-1f, 1f) * 32000).toInt().toShort(); var o = 0; while (o < s.size && run) { val w = t.write(s, o, s.size - o); if (w <= 0) { if (w < 0) { Log.w("Lanternwake", "Audio write $w"); run = false }; break }; o += w } } } catch (e: IllegalStateException) { Log.w("Lanternwake", "Audio stopped", e) } }, "band").also { it.start() }
    }
    fun stop() { if (!run && track == null) return; run = false; try { track?.pause(); track?.flush() } catch (_: IllegalStateException) { }; thread?.join(400); track?.release(); track = null; thread = null; am.abandonAudioFocusRequest(focus) }
    private val ts = AudioTimestamp(); private var anchorF = 0.0; private var anchorN = 0L; private var lastAsk = 0L; private var out = 0.0
    /** Smoothed so the picture never jumps: the clock is nudged, and only snaps when it is far off. */
    fun heard(nanos: Long): Double {
        val t = track ?: return mix.frame.toDouble(); val sr = mix.sr
        if (nanos - lastAsk > 200_000_000L || anchorN == 0L) { lastAsk = nanos; val good = try { t.getTimestamp(ts) } catch (_: IllegalStateException) { false }; val f: Double; val n: Long
            if (good && ts.framePosition > 0) { f = ts.framePosition.toDouble(); n = ts.nanoTime } else { f = max(0.0, (t.playbackHeadPosition.toLong() and 0xffffffffL) - sr * .045); n = nanos }
            if (anchorN == 0L) { anchorF = f; anchorN = n } else { val guess = anchorF + (n - anchorN) * 1e-9 * sr; val e = f - guess; anchorF = guess + if (abs(e) > sr * .08) e else e * .2; anchorN = n } }
        val h = base + anchorF + (nanos - anchorN) * 1e-9 * sr; out = if (abs(h - out) > sr * .1) h else max(out, h); return min(out, mix.frame.toDouble())
    }
    /** About a fifth of a second in hand, so that screen recording or a busy moment cannot starve the band. The picture follows what is heard, so it costs no sync. */
    private companion object { const val DEPTH = 9600 }
}
