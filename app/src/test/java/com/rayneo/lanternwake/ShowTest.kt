package com.rayneo.lanternwake

import android.view.MotionEvent
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.*

class ShowTest {
    private val dir = File("src/main/assets/midi"); private val songs = dir.resolve("lists.tsv").readLines().map { val c = it.split('\t'); Song(c[1], c[2], c[3], false, c[0]) }
    private fun load(s: Song) = Midi.read(dir.resolve(s.file).readBytes(), s.file, s.title, s.by)
    private val box by lazy { ToyBox(File("src/main/assets/toys.bin").readBytes()) }
    private class Mem : Store { val m = HashMap<String, String>(); override fun get(k: String) = m[k]; override fun put(k: String, v: String) { m[k] = v } }

    @Test fun thereAreAtLeastFifteenAnthemsAndEveryOneLoads() {
        assertTrue(songs.size >= 15); for (s in songs) { val q = load(s); assertTrue(s.title, q.length in 30f..150f && q.notes.size > 300); for (r in Role.entries) assertTrue("${s.title} has no $r", q.part(r).isNotEmpty()); assertTrue(q.beats.toList().zipWithNext().all { (a, b) -> b > a }) }
    }
    /** The heart of it: for every figure, in every song, the blow peaks on the note itself. */
    @Test fun everyMechanismStrikesOnItsNotes() {
        val park = Park(box); var checked = 0; var worst = 0f; var worstWho = ""
        for (s in songs) { val q = load(s); park.bind(q); for (r in park.rides) for (f in r.figures) { assertTrue("${f.name} has no music in ${s.title}", f.v.isNotEmpty() && f.v.all { it.size > 0 })
            for (v in f.v) for (i in 0 until v.size step max(1, v.size / 3)) { val t = v.on[i]; assertTrue("${f.name} misses ${s.title} at $t", v.strike(t) > .97f); val room = min(.06f, .45f * min(if (i > 0) t - v.on[i - 1] else 1f, if (i + 1 < v.size) v.on[i + 1] - t else 1f)); var best = v.strike(t); var at = 0f; for (k in -12..12) { if (abs(k * .005f) > room) continue; val x = v.strike(t + k * .005f); if (x > best + 1e-4f) { best = x; at = k * .005f } }; if (abs(at) > worst) { worst = abs(at); worstWho = "${f.name} in ${s.title}" }; checked++ } } }
        println("SYNC $checked strikes checked, furthest peak from its note ${(worst * 1000).roundToInt()} ms ($worstWho)"); assertTrue(worst <= .0101f)
    }
    /** Runs real songs through the mixer and finds where the sound actually begins. */
    @Test fun theSoundStartsOnTheSampleTheFigureStrikes() {
        val sr = 48000; for ((pitch, prog, ch) in listOf(Triple(69, 56, 0), Triple(38, 0, 9), Triple(79, 9, 4))) { val at = .731f; val n = Note(at, at + .4f, pitch, 110, ch, prog, 1f, 0f, 0, "x"); val sc = Score("x", "x", "x", arrayOf(n), 3f, floatArrayOf(0f), floatArrayOf(0f)); val m = Mixer(sr); m.music = 1f; m.play(sc, 0f, 7); val b = FloatArray(480 * 2); var first = -1L; var f = 0L; var peak = 0f; while (f < sr) { m.render(b, 480); for (i in 0 until 480) { val a = abs(b[i * 2]); peak = max(peak, a); if (first < 0 && a > .004f) first = f + i }; f += 480 }
            val late = first / sr.toFloat() - at; println("AUDIO pitch $pitch starts ${(late * 1000).roundToInt()} ms after its note, peak $peak"); assertTrue("starts $late", late in -.0005f..0.012f); val sp = m.spanAt(sr / 2L); assertEquals(7, sp.gen); assertEquals(.5f, m.songTime(sp, sr / 2.0), .001f) }
    }
    @Test fun pausingHoldsTheSongClock() { val m = Mixer(48000); m.play(load(songs[0]), 0f, 1); val b = FloatArray(960); repeat(100) { m.render(b, 480) }; m.pause(true); repeat(100) { m.render(b, 480) }; m.pause(false); repeat(100) { m.render(b, 480) }; assertEquals(1f, m.songTime(m.spanAt(90000), 90000.0), .001f); assertEquals(1.5f, m.songTime(m.spanAt(120000), 120000.0), .001f) }
    @Test fun aSoundEffectLandsOnItsMomentOfTheSong() { val sr = 48000; val sc = Score("x", "x", "x", arrayOf(Note(3f, 3.1f, 60, 1, 0, 0, 0f, 0f, 0, "")), 5f, floatArrayOf(0f), floatArrayOf(0f)); val m = Mixer(sr); m.effects = 1f; m.play(sc, 0f, 1); val b = FloatArray(960); repeat(20) { m.render(b, 480) }; m.fx(Fx.STAMP, 1f, 0f, 1f, .6f); var first = -1; for (k in 20 until 100) { m.render(b, 480); for (i in 0 until 480) if (first < 0 && abs(b[2 * i]) > .01f) first = k * 480 + i }; assertEquals(.6f, first / 48000f, .003f) }
    @Test fun strangeFilesAreRefusedPolitely() { val good = dir.resolve(songs[1].file).readBytes(); val rnd = java.util.Random(4); for (bytes in listOf(ByteArray(0), "not midi at all, only words here".toByteArray(), good.copyOf(300), good.copyOf(40))) try { Midi.read(bytes, "x") } catch (_: IllegalArgumentException) { }
        repeat(400) { val b = good.copyOf(); repeat(6) { b[rnd.nextInt(b.size)] = rnd.nextInt().toByte() }; try { Midi.read(b, "x") } catch (_: IllegalArgumentException) { } } }
    /** A bare one-track piano file still moves every figure. */
    @Test fun aPlainPianoFileDrivesTheWholePark() {
        val ev = java.io.ByteArrayOutputStream()
        fun b(vararg x: Int) { for (i in x) ev.write(i) }
        for (i in 0 until 48) { b(0, 0x90, 60 + i % 12, 90); b(0, 48, 80); b(0x60, 60 + i % 12, 0); b(0, 48, 0) }; b(0, 0xFF, 0x2F, 0); val t = ev.toByteArray(); val head = byteArrayOf(77, 84, 104, 100, 0, 0, 0, 6, 0, 0, 0, 1, 0, 96, 77, 84, 114, 107, 0, 0, (t.size shr 8).toByte(), t.size.toByte())
        val s = Midi.read(head + t, "mine.mid"); assertEquals(96, s.notes.size); assertEquals("mine", s.title); val park = Park(box); park.bind(s); for (r in park.rides) for (f in r.figures) assertTrue(f.name, f.v.all { it.size > 0 })
    }
    private fun show(store: Store = Mem()): Pair<Show, Mixer> { val m = Mixer(48000); val lib = Library({ dir.resolve(it.file).readBytes() }, songs) { emptyList() }; val s = Show(Park(box), box, lib, m, store, true); s.settle(); return s to m }
    @Test fun slidingChangesSeatsAndDoubleTapOpensSettings() {
        val (s, m) = show(); val b = FloatArray(1600); val i = Intent(); var f = 0.0
        fun go(n: Int = 1) { repeat(n) { m.render(b, 800); f += 800; s.frame(1 / 60f, i, f); i.stepX = 0; i.stepY = 0; i.tap = false; i.back = false; i.centre = false } }
        go(30); assertEquals(1, s.seat); i.stepX = 1; go(); assertEquals(2, s.seat); go(60); repeat(6) { i.stepX = 1; go(5) }; assertEquals(1, s.seat); i.stepX = -1; go(); assertEquals(0, s.seat)
        i.back = true; go(); assertTrue(s.open); i.stepX = 1; go(); assertEquals(1, s.row); assertEquals("the seat stays put in settings", 0, s.seat); val was = s.song!!.title; i.tap = true; go(); assertTrue(s.held); i.stepX = 1; go(); i.tap = true; go(); assertFalse(s.held); s.settle(); go(20); assertNotEquals(was, s.song!!.title); i.back = true; go(); assertFalse(s.open)
    }
    @Test fun aWholeGrandTourRunsWithoutTrouble() {
        val (s, m) = show(); s.set("pace", 2); val b = FloatArray(3200); val i = Intent(); var f = 0.0; val seen = HashSet<Int>(); val heard = HashSet<String>(); var t = 0f; var most = 0; var glow = 0
        while (t < 1300f && !(seen.size == 9 && s.ride == 0 && t > 200)) { m.render(b, 1600); assertTrue(b.all { it.isFinite() && abs(it) <= 1f }); f += 1600; s.frame(1 / 30f, i, f); seen += s.ride; s.song?.let { heard += it.title }; most = max(most, s.bench.copies); glow = max(glow, s.bench.gn / 6); t += 1 / 30f; if ((t * 30).toInt() % 60 == 0) Thread.sleep(2) }
        println("TOUR nine rides in ${t.roundToInt()} s at the brisk pace, ${heard.size} songs, at most $most parts and $glow glows in view"); assertEquals(9, seen.size); assertTrue(heard.size >= 3)
    }
    @Test fun costPerFrame() { val (s, m) = show(); s.set("pace", 1); val b = FloatArray(1600); val i = Intent(); var f = 0.0; var a = 0L; var v = 0L; var worst = 0L; for (k in 0 until 6000) { val t0 = System.nanoTime(); m.render(b, 800); val t1 = System.nanoTime(); f += 800; s.frame(1 / 60f, i, f); val t2 = System.nanoTime(); if (k > 1500) { a += t1 - t0; v += t2 - t1; worst = max(worst, t2 - t1) } }
        println("COST on this Mac, per 60 fps frame: band ${a / 4500 / 1000} us, mechanisms ${v / 4500 / 1000} us"); assertTrue(a / 4500 < 1_500_000 && v / 4500 < 1_500_000) }
    /** Figures that turn once a bar need the first downbeat to sit on a bar line, pickups included. */
    @Test fun downbeatsSitOnBarLines() { for (s in songs) { val q = load(s); val bass = q.part(Role.TIMPANI).map { it.on } + q.part(Role.BASS).map { it.on }; val hit = q.bars.count { b -> bass.any { abs(it - b) < .02f } }; assertTrue("${s.title}: $hit of ${q.bars.size}", hit > q.bars.size * .8f) } }
    @Test fun scaresSpringOnTheBeatAndCanBeTurnedOff() {
        for (on in listOf(1, 0)) { val (s, m) = show(); s.set("scares", on); s.jump(3, 1f); s.settle(); assertTrue(s.park.rides[3].haunted); val b = FloatArray(1600); val i = Intent(); var f = 0.0; val fired = HashMap<Int, Float>(); var loud = 0f; var was = FloatArray(8) { Park.REST }; var t = 0f
            while (s.ride == 3 && t < 230f) { m.render(b, 800); f += 800; s.frame(1 / 60f, i, f); t += 1 / 60f; for (k in 0..3) { val u = s.park.jolt[k]; if (was[k] < 0f && u in 0f..1f) { fired[k] = s.songT - u; val near = s.song!!.beats.minOf { abs(it - (s.songT - u)) }; assertTrue("scare $k is ${near}s from a beat", near < .03f) }; was[k] = u }; for (x in b) loud = max(loud, abs(x)) }
            println("SCARES ${if (on == 1) "on" else "off"}: ${fired.size} sprang, loudest sample $loud"); assertEquals(if (on == 1) 4 else 0, fired.size); assertTrue(loud <= .83f) }
    }
    @Test fun everyRidePlaysItsOwnList() { val (s, m) = show(); val b = FloatArray(1600); val i = Intent(); var f = 0.0; fun go(n: Int) { repeat(n) { m.render(b, 800); f += 800; s.frame(1 / 60f, i, f) } }
        go(30); assertEquals(7, s.park.rides.map { it.list }.distinct().size); for (r in s.park.rides.indices.reversed()) { s.jump(r, 5f); s.settle(); go(30); val mine = songs.filter { it.list == s.park.rides[r].list }.map { it.title }; assertTrue("${s.park.rides[r].name} has ${mine.size}", mine.size >= 6); assertTrue(s.song!!.title in mine) } }
    @Test fun firefliesLiveInEveryRide() { val (s, m) = show(); val b = FloatArray(1600); val i = Intent(); var f = 0.0; for (r in s.park.rides.indices) { s.jump(r, 30f); s.settle(); repeat(20) { m.render(b, 800); f += 800; s.frame(1 / 60f, i, f) }; assertTrue("${s.park.rides[r].name} has ${s.flies}", s.flies > 30); assertTrue(s.bench.gn < s.bench.glow.size / 9) } }
    @Test fun templeGestures() {
        var now = 1000L; val p = Temple { now }; val i = Intent()
        fun tap(t: Long) { p.finger(MotionEvent.ACTION_DOWN, 100f, 100f, t); p.finger(MotionEvent.ACTION_UP, 102f, 100f, t + 60) }
        tap(1000); now = 1100; p.drain(i); assertFalse(i.tap); now = 1400; p.drain(i); assertTrue(i.tap); tap(3000); tap(3200); now = 3600; p.drain(i); assertTrue(i.back && !i.tap)
        tap(5000); p.tapped(2, 5080); now = 5500; p.drain(i); assertTrue("one click seen twice is one tap", i.tap && !i.back)
        p.finger(MotionEvent.ACTION_DOWN, 100f, 100f, 7000); for (k in 1..10) p.finger(MotionEvent.ACTION_MOVE, 100f + k * 20, 102f, 7000L + k * 10); p.finger(MotionEvent.ACTION_UP, 300f, 102f, 7110); p.drain(i); assertEquals(1, i.stepX); p.drain(i); assertEquals("a short slide is one seat", 0, i.stepX)
        p.finger(MotionEvent.ACTION_DOWN, 300f, 100f, 9000); p.finger(MotionEvent.ACTION_MOVE, 250f, 100f, 9030); p.finger(MotionEvent.ACTION_UP, 250f, 100f, 9050); p.drain(i); assertEquals("so is a flick", -1, i.stepX)
    }
    @Test fun lookingAllTheWayRound() { val h = HeadPose()
        fun world(a: Float) = floatArrayOf(cos(a), 0f, sin(a), 0f, 1f, 0f, -sin(a), 0f, cos(a))
        h.sample(world(.4f)); for (k in 0..35) { val a = k * TAU / 36; h.sample(world(.4f + a)); val d = atan2(h.rel[6], h.rel[8]); assertEquals(0f, wrap(d - a, TAU), .001f) }; h.recentre(); assertEquals(1f, h.rel[8], .001f) }
}
