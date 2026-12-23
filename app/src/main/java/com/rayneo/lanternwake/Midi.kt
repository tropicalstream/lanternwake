package com.rayneo.lanternwake

import kotlin.math.*

enum class Role { LEAD, HARMONY, BASS, DESCANT, SPARKLE, TIMPANI, DRUMS }

class Note(@JvmField val on: Float, @JvmField val off: Float, @JvmField val pitch: Int, @JvmField val vel: Int, @JvmField val ch: Int,
           @JvmField val program: Int, @JvmField val gain: Float, @JvmField val pan: Float, @JvmField val track: Int, @JvmField val name: String)

/** The notes one mechanism answers to. All motion is a pure function of song time, so nothing can drift. */
class Voice(@JvmField val on: FloatArray, @JvmField val off: FloatArray, @JvmField val vel: FloatArray, @JvmField val pitch: IntArray) {
    private var hint = -1
    val size get() = on.size
    /** Index of the latest note at or before t, or -1. */
    fun last(t: Float): Int {
        var i = hint.coerceIn(-1, on.size - 1)
        if (i >= 0 && on[i] > t || i + 8 < on.size && on[i + 8] <= t) { var lo = -1; var hi = on.size; while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (on[m] <= t) lo = m else hi = m }; i = lo }
        else while (i + 1 < on.size && on[i + 1] <= t) i++
        hint = i; return i
    }
    /** A mechanical blow. It winds up before the note, reaches 1 exactly on it, then recoils. */
    fun strike(t: Float, lead: Float = .17f, back: Float = .22f): Float {
        val i = last(t); val after = if (i >= 0) exp(-(t - on[i]) / back) else 0f; if (i + 1 >= on.size) return after
        val gap = if (i >= 0) on[i + 1] - on[i] else 9f; val l = min(lead, gap * .8f); val d = on[i + 1] - t; if (d >= l) return after
        val u = 1 - d / l; return max(after * (1 - u), u * u * u) - .22f * sin(PI.toFloat() * u) * (1 - u)
    }
    /** Light and sound energy: a short soft attack, then decay. */
    fun ring(t: Float, decay: Float = .5f): Float { val i = last(t); if (i < 0) return 0f; val d = t - on[i]; return vel[i] * min(1f, .35f + d / .05f) * exp(-d / decay) }
    /** 1 while the note sounds, with soft edges that open just ahead of it. */
    fun held(t: Float, a: Float = .07f, r: Float = .16f): Float {
        val i = last(t + a); if (i < 0) return 0f; val up = ((t + a - on[i]) / a).coerceIn(0f, 1f); val down = 1 - ((t - off[i]) / r).coerceIn(0f, 1f)
        val prev = if (i > 0) 1 - ((t - off[i - 1]) / r).coerceIn(0f, 1f) else 0f; return max(min(up, down), prev * (1 - up) + 0f)
    }
    /** Notes so far, easing into each one: drives ratchets, cranks and turntables a notch at a time. */
    fun count(t: Float, lead: Float = .16f): Float { val i = last(t); if (i + 1 >= on.size) return i + 1f; val gap = if (i >= 0) on[i + 1] - on[i] else 9f; val u = (1 - (on[i + 1] - t) / min(lead, gap)).coerceIn(0f, 1f); return i + 1f + u * u * (3 - 2 * u) }
    /** Pitch as a smooth 0..1 height within this voice, arriving on each note. */
    fun height(t: Float): Float {
        if (on.isEmpty()) return .5f; val i = last(t); val a = pitch[max(0, i)]; if (i + 1 >= on.size) return level(a); val u = (1 - (on[i + 1] - t) / .14f).coerceIn(0f, 1f); return lerp(level(a), level(pitch[i + 1]), u * u * (3 - 2 * u))
    }
    private val lo = pitch.minOrNull() ?: 0; private val hi = pitch.maxOrNull() ?: 1
    private fun level(p: Int) = if (hi == lo) .5f else (p - lo) / (hi - lo).toFloat()
    fun since(t: Float): Float { val i = last(t); return if (i < 0) 99f else t - on[i] }
    fun until(t: Float): Float { val i = last(t); return if (i + 1 < on.size) on[i + 1] - t else 99f }
    companion object {
        fun of(n: List<Note>): Voice {   // simultaneous notes are one blow
            val k = ArrayList<Note>(); val ends = ArrayList<Float>(); for (x in n) if (k.isNotEmpty() && x.on - k.last().on < .012f) ends[ends.size - 1] = max(ends.last(), x.off) else { k += x; ends += x.off }
            return Voice(FloatArray(k.size) { k[it].on }, FloatArray(k.size) { ends[it] }, FloatArray(k.size) { (k[it].vel / 110f).coerceIn(.35f, 1f) }, IntArray(k.size) { k[it].pitch })
        }
    }
}

enum class Drum(vararg val keys: Int) { KICK(35, 36, 41, 43), SNARE(37, 38, 39, 40, 45, 47, 48, 50), CYMBAL(49, 51, 52, 53, 55, 57, 59), TICK(42, 44, 46, 54, 56, 69, 70, 75, 76, 77, 80, 81, 82, 83) }

class Score(val file: String, val title: String, val by: String, val notes: Array<Note>, val length: Float, val beats: FloatArray, val bars: FloatArray) {
    private val roles: Map<Role, List<Note>> = cast()
    /** Never empty: a file without, say, timpani lends that role its nearest relative, so no mechanism is left standing. */
    fun part(r: Role): List<Note> {
        roles[r]?.takeIf { it.isNotEmpty() }?.let { return it }
        val tuned = notes.filter { it.ch != 9 }.ifEmpty { notes.toList() }
        return when (r) {
            Role.LEAD -> skyline(tuned, true); Role.BASS -> skyline(tuned, false); Role.HARMONY -> (tuned - skyline(tuned, true).toSet()).ifEmpty { tuned }
            Role.DESCANT, Role.SPARKLE -> part(Role.LEAD); Role.TIMPANI -> part(Role.BASS); Role.DRUMS -> emptyList()
        }
    }
    private fun skyline(n: List<Note>, top: Boolean): List<Note> { val out = ArrayList<Note>(); for (x in n) { val l = out.lastOrNull(); if (l != null && abs(l.on - x.on) < .012f) { if (top == (x.pitch > l.pitch)) out[out.size - 1] = x } else out += x }; return out }
    private fun cast(): Map<Role, List<Note>> {
        val named = mapOf("lead" to Role.LEAD, "harmony" to Role.HARMONY, "bass" to Role.BASS, "descant" to Role.DESCANT, "sparkle" to Role.SPARKLE, "timpani" to Role.TIMPANI, "drums" to Role.DRUMS)
        val groups = notes.groupBy { it.track * 16 + it.ch }; val out = HashMap<Role, MutableList<Note>>()
        fun give(r: Role, n: List<Note>) { out.getOrPut(r) { ArrayList() } += n }
        val loose = ArrayList<List<Note>>()
        for (g in groups.values) { val f = g[0]; val tag = named[f.name.trim().lowercase()]
            when { f.ch == 9 -> give(Role.DRUMS, g); tag != null -> give(tag, g); f.program == 47 -> give(Role.TIMPANI, g); f.program in 32..39 || f.program == 58 -> give(Role.BASS, g); f.program in 8..15 -> give(Role.SPARKLE, g); else -> loose += g } }
        if (loose.size > 1) {   // several unnamed parts: highest sings, lowest walks, the thickest harmonises
            val by = loose.sortedByDescending { g -> g.sumOf { it.pitch } / g.size }.toMutableList(); give(Role.LEAD, by.removeAt(0))
            if (out[Role.BASS] == null && by.isNotEmpty()) give(Role.BASS, by.removeAt(by.size - 1)); by.sortByDescending { it.size }; by.forEachIndexed { i, g -> give(if (i % 2 == 0) Role.HARMONY else Role.DESCANT, g) }
        } else loose.firstOrNull()?.let { g -> if (out[Role.LEAD] == null) { if (out[Role.BASS] == null) { val t = skyline(g, true); val b = skyline(g, false); give(Role.LEAD, t); if (b != t) give(Role.BASS, b) } else give(Role.LEAD, skyline(g, true)); val mid = g - out[Role.LEAD]!!.toSet(); if (mid.isNotEmpty()) give(Role.HARMONY, mid) } else give(Role.HARMONY, g) }
        out.values.forEach { l -> l.sortBy { it.on } }; return out
    }
    val pulse = Voice(beats, FloatArray(beats.size) { beats[it] + .2f }, FloatArray(beats.size) { .8f }, IntArray(beats.size) { 60 + it % 2 * 7 })
    val bar = Voice(bars, FloatArray(bars.size) { bars[it] + .4f }, FloatArray(bars.size) { 1f }, IntArray(bars.size) { 60 })
    fun voice(r: Role) = if (r == Role.DRUMS) Voice.of(part(r)).orPulse() else Voice.of(part(r)).orPulse()
    fun drum(d: Drum): Voice = Voice.of(part(Role.DRUMS).filter { it.pitch in d.keys }).let { if (it.size > 0) it else if (d == Drum.CYMBAL) bar else pulse }
    private fun Voice.orPulse() = if (size > 0) this else pulse
    /** Shares a part out among n figures from low to high, so each one owns certain pitches, like handbell ringers. */
    fun split(r: Role, n: Int): Array<Voice> {
        val p = part(r); if (p.isEmpty()) return Array(n) { pulse }; val pitches = p.map { it.pitch }.distinct().sorted(); val slot = HashMap<Int, Int>()
        if (pitches.size >= n) pitches.forEachIndexed { i, q -> slot[q] = i * n / pitches.size }
        return Array(n) { k -> Voice.of(if (pitches.size >= n) p.filter { slot[it.pitch] == k } else { val q = pitches[k * pitches.size / n]; p.filter { it.pitch == q } }) }
    }
}

object Midi {
    /** Reads any Standard MIDI File: formats 0 and 1, running status, tempo maps, meters, sustain pedal. */
    fun read(d: ByteArray, file: String, title: String? = null, by: String? = null): Score {
        var p = 0
        fun u8() = if (p < d.size) d[p++].toInt() and 255 else throw IllegalArgumentException("The file ends too early")
        fun u16() = u8() shl 8 or u8()
        fun u32() = u16() shl 16 or u16()
        fun vlq(): Int { var v = 0; for (i in 0..3) { val b = u8(); v = v shl 7 or (b and 127); if (b < 128) return v }; throw IllegalArgumentException("Bad length") }
        require(d.size > 22 && u32() == 0x4D546864) { "Not a MIDI file" }; val hl = u32(); val fmt = u16(); val nt = u16(); val div = u16(); require(hl >= 6 && fmt in 0..1 && nt in 1..512) { "Unsupported MIDI format" }; p = 8 + hl
        val smpte = div and 0x8000 != 0; val ppq = if (smpte) max(1, (256 - (div shr 8)) * (div and 255)) else max(1, div)
        class Raw(val a: Long, var b: Long, val pitch: Int, val vel: Int, val ch: Int, val prog: Int, val g: Float, val pan: Float, val tr: Int)
        val raw = ArrayList<Raw>(); val tempo = ArrayList<Pair<Long, Int>>(); val meter = ArrayList<Pair<Long, Float>>(); val names = Array(nt) { "" }; var first: String? = null; var end = 0L
        for (tr in 0 until nt) {
            if (p + 8 > d.size) break; val id = u32(); val len = u32(); val stop = (p.toLong() + (len.toLong() and 0xffffffffL)).coerceAtMost(d.size.toLong()).toInt(); if (id != 0x4D54726B) { p = stop; continue }
            var t = 0L; var run = 0; val prog = IntArray(16); val vol = IntArray(16) { 100 }; val ex = IntArray(16) { 127 }; val pan = IntArray(16) { 64 }; val pedal = BooleanArray(16); val open = HashMap<Int, ArrayDeque<Raw>>(); val sus = Array(16) { ArrayList<Raw>() }
            while (p < stop) {
                t += vlq(); var s = u8(); if (s < 128) { require(run != 0) { "Damaged track" }; p--; s = run } else if (s < 0xF0) run = s; val c = s and 15
                when (s shr 4) {
                    8, 9 -> { val k = u8(); val v = u8(); if (s shr 4 == 9 && v > 0) { val r = Raw(t, -1, k, v, c, prog[c], vol[c] * ex[c] / 16129f, pan[c] / 64f - 1, tr); raw += r; open.getOrPut(c * 128 + k) { ArrayDeque() }.addLast(r); require(raw.size < 200_000) { "Too many notes" } }
                        else open[c * 128 + k]?.removeFirstOrNull()?.let { if (pedal[c]) sus[c] += it else it.b = t } }
                    10 -> { u8(); u8() }
                    11 -> { val k = u8(); val v = u8(); when (k) { 7 -> vol[c] = v; 10 -> pan[c] = v; 11 -> ex[c] = v; 64 -> { pedal[c] = v >= 64; if (!pedal[c]) { sus[c].forEach { it.b = t }; sus[c].clear() } } } }
                    12 -> prog[c] = u8()
                    13 -> u8()
                    14 -> { u8(); u8() }
                    else -> if (s == 0xFF) { val k = u8(); val n = vlq(); val q = p; require(n >= 0 && q + n <= d.size) { "Damaged track" }
                        when { k == 0x51 && n == 3 -> tempo += t to max(1000, u8() shl 16 or (u8() shl 8) or u8()); k == 0x58 && n >= 2 -> { val a = u8(); val b = u8(); if (a > 0) meter += t to (if (b == 3 && a % 3 == 0) a / 3 * 1.5f else a * 4f / (1 shl b.coerceAtMost(6))) }; k == 3 && names[tr].isEmpty() -> { names[tr] = String(d, q, n, Charsets.UTF_8).filter { it >= ' ' }.take(60); if (first == null) first = names[tr] } }
                        p = q + n; if (k == 0x2F) p = stop }
                    else if (s == 0xF0 || s == 0xF7) p += vlq() else if (s == 0xF2) p += 2 else if (s == 0xF3) p++
                }
            }
            open.values.forEach { q -> q.forEach { it.b = t } }; sus.forEach { q -> q.forEach { it.b = t } }; end = max(end, t); p = stop
        }
        require(raw.isNotEmpty()) { "There are no notes in this file" }
        tempo.sortBy { it.first }; meter.sortBy { it.first }; val tt = ArrayList<Triple<Long, Double, Double>>(); var at = 0.0; var spt = if (smpte) 1.0 / ppq else .5 / ppq; tt += Triple(0L, 0.0, spt)
        if (!smpte) for ((k, us) in tempo) { val l = tt.last(); at = l.second + (k - l.first) * l.third; spt = us / 1e6 / ppq; if (k == l.first) tt[tt.size - 1] = Triple(k, at, spt) else tt += Triple(k, at, spt) }
        val keys = LongArray(tt.size) { tt[it].first }
        fun sec(k: Long): Float { var i = keys.binarySearch(k); if (i < 0) i = -i - 2; val l = tt[max(0, i)]; return (l.second + (k - l.first) * l.third).toFloat() }
        // Trim silence before the first note so the show starts with the music
        val lead = max(0f, sec(raw.minOf { it.a }) - .35f); val stopTick = min(end, raw.maxOf { it.b } + ppq)
        val notes = raw.map { Note(sec(it.a) - lead, max(sec(it.b), sec(it.a) + .04f) - lead, it.pitch, it.vel, it.ch, it.prog, it.g, it.pan, it.tr, names[it.tr]) }.sortedBy { it.on }.toTypedArray()
        val beats = ArrayList<Float>(); val bars = ArrayList<Float>(); var mi = 0; var barStart = 0L; var per = meter.firstOrNull()?.takeIf { it.first == 0L }?.second ?: 4f; val compound = meter.any { it.second % 1.5f == 0f && it.second % 1f != 0f }; val step = if (compound) 1.5 else 1.0
        while (barStart <= stopTick && bars.size < 20000) { while (mi < meter.size && meter[mi].first <= barStart) per = meter[mi++].second; bars += sec(barStart) - lead; var b = 0.0; while (b < per - .01) { beats += sec(barStart + (b * ppq).toLong()) - lead; b += step }; barStart += max(1L, (per.toDouble() * ppq).toLong()) }
        return Score(file, title ?: first?.takeIf { it.isNotBlank() } ?: file.substringBeforeLast('.'), by ?: "Your own MIDI file", notes, notes.maxOf { it.off } + 1.2f, beats.filter { it >= -.01f }.toFloatArray(), bars.filter { it >= -.01f }.toFloatArray())
    }
}
