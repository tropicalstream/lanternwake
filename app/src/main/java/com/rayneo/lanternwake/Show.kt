package com.rayneo.lanternwake

import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.*

interface Store { fun get(k: String): String?
        fun put(k: String, v: String) }
class Song(val file: String, val title: String, val by: String, val own: Boolean, val list: String = "anthems")
/** The built-in anthems plus anything the rider has dropped into the app's midi folder. */
class Library(private val read: (Song) -> ByteArray, private val builtIn: List<Song>, private val dropped: () -> List<Song>) {
    /** Every ride keeps a list of its own; several rides may share one. */
    private var lists: Map<String, List<Song>> = emptyMap()
    operator fun get(list: String): List<Song> = lists[list] ?: lists["anthems"] ?: lists.values.first()
    val count get() = lists.values.sumOf { it.size }
    fun rescan() { lists = (builtIn + dropped()).groupBy { it.list } }
    fun load(s: Song) = if (s.own) Midi.read(read(s), s.file) else Midi.read(read(s), s.file, s.title, s.by)
    init { rescan() }
}

class Seat(val name: String, val x: Float, val y: Float, val z: Float, val pitch: Float = 0f)
val SEATS = listOf(Seat("Figurehead", 0f, 1.25f, -2.9f), Seat("Front row", 0f, 1.32f, -.72f), Seat("Left side", -.5f, 1.28f, .2f), Seat("Right side", .5f, 1.28f, .2f), Seat("Back row", 0f, 1.42f, 1.1f), Seat("Lantern mast", 0f, 2.75f, .9f, -.16f), Seat("The boat behind", 0f, 2.0f, 5.4f, -.1f))

/** One line of settings. Tap to take hold of it, slide to change it, tap to let go. */
class Option(val key: String, val label: String, val start: Int, val say: () -> List<String>) { var at = start }

/** What to write on the glasses. Drawn once per change into a texture shared by both eyes. */
class Hud {
    class Text(val s: String, val x: Float, val y: Float, val size: Float, val color: Int, val align: Int, val bold: Boolean); class Box(val x: Float, val y: Float, val w: Float, val h: Float, val color: Int, val r: Float)
    val texts = ArrayList<Text>(); val boxes = ArrayList<Box>(); var stamp = 0; var alpha = 0f
    fun text(s: String, x: Float, y: Float, size: Float, color: Int, align: Int = 0, bold: Boolean = false) { texts += Text(s, x, y, size, color, align, bold) }
    fun box(x: Float, y: Float, w: Float, h: Float, c: Int, r: Float = 10f) { boxes += Box(x, y, w, h, c, r) }
}
/** Where the rider's head is, ready for the renderer. */
class Gaze { val eye = FloatArray(3); val right = FloatArray(3); val up = FloatArray(3); val back = FloatArray(3); var tanY = .3f; var aspect = 4f / 3f; var sep = .062f; var focus = 4f; val lamp = FloatArray(3); val tint = FloatArray(3); var sat = 1f; var gain = 1f; var glow = 1f; var fade = 1f; var beat = 0f; var pool = -99f; val boat = FloatArray(6); val lights = FloatArray(6 * 7) }

class Show(val park: Park, val box: ToyBox, private val lib: Library, private val mix: Mixer, private val store: Store, private val hasHead: Boolean) {
    private class Bound(val score: Score, val casts: List<Array<Voice>>, val gen: Int) { val sky = score.voice(Role.SPARKLE); val lead = score.voice(Role.LEAD) }
    val bench = Bench(box); val view = Gaze(); val hud = Hud(); private val figures = park.rides.flatMap { it.figures }; private val worker = Executors.newSingleThreadExecutor { Thread(it, "songs").apply { isDaemon = true } }
    private val rideO = Option("ride", "Ride", 0) { listOf("Grand Tour") + park.rides.map { it.name.removePrefix("The ") } }; private val songO = Option("song", "Music", 0) { lib[park.rides[ride].list].map { it.title } }; private val scareO = Option("scares", "Jump scares", 1) { listOf("Off", "Mild") }; private val orderO = Option("order", "Playlist", 0) { listOf("In order", "Shuffle", "Repeat one") }
    private val viewO = Option("view", "View", 0) { listOf("360 look", "Guided + 360", "Fixed") }; private val paceO = Option("pace", "Ride speed", 1) { listOf("Lazy", "Classic", "Brisk") }; private val colorO = Option("colour", "Colours", 0) { listOf("Candlelight", "Moonlight", "Full colour", "Daylight") }
    private val lightO = Option("light", "Brightness", 2) { listOf("1", "2", "3", "4", "5") }; private val glowO = Option("glow", "Lantern glow", 1) { listOf("Soft", "Classic") }; private val musicO = Option("music", "Music", 8) { (0..10).map { "$it" } }; private val fxO = Option("fx", "Sound effects", 7) { (0..10).map { "$it" } }
    private val depthO = Option("depth", "3D depth", 2) { listOf("Off", "Gentle", "Natural", "Deep") }; private val lensO = Option("lens", "Lens", 0) { listOf("Wide", "True size") }; private val syncO = Option("sync", "Speaker delay", 0) { (0..16).map { "${it * 25} ms" } }; private val wordsO = Option("words", "Captions", 1) { listOf("Off", "On") }
    val options = listOf(rideO, songO, orderO, scareO, viewO, paceO, colorO, lightO, glowO, musicO, fxO, depthO, lensO, syncO, wordsO); private val actions = listOf("Recentre view", "Back to the ride", "Leave the park")
    var ride = 0; private set; var s = 0f; private set; var seat = 1; private set; var open = false; private set; var row = 0; private set; var held = false; private set
    var quit: () -> Unit = {}; var recentre: () -> Unit = {}; val song get() = cur?.score; var songT = 0f; private set
    private var cur: Bound? = null; private var pending: Future<Bound>? = null; private var waiting: Bound? = null; private var gen = 0; private var cueTo = 0f; private var clock = 0f
    private var seatFrom = SEATS[1]; private var seatU = 1f; private var speed = 0f; private var fade = 0f; private var leaving = false; private var hold = 1.2f; private var guide = 0f; private var guideTo = 0f; private var guideT = 0f; private var scene = -1; private var chain = 0f; private var creak = 0f; private var bell = 0f
    private var line1 = ""; private var line2 = ""; private var lineT = 99f; private var lineLen = 0f; private var hudKey = ""; private var asked: Song? = null; private var bad = 0; private val due = FloatArray(8) { Float.NaN }; private val rang = BooleanArray(8); private var lull = 0f
    /** Where each list was left, so coming back to a ride picks up its music where it stopped. */
    private val places = HashMap<String, String>(); private val listName get() = park.rides[ride].list; private val list get() = lib[listName]
    init { for (o in options) store.get(o.key)?.toIntOrNull()?.let { o.at = it.coerceIn(0, max(0, o.say().size - 1)) }; store.get("seat")?.toIntOrNull()?.let { seat = it.coerceIn(0, SEATS.size - 1) }; seatFrom = SEATS[seat]; store.get("songfile")?.let { places["anthems"] = it }; for (r in park.rides) store.get("song.${r.list}")?.let { places[r.list] = it }; ride = max(0, rideO.at - 1); find(); apply(); request(); announce(park.rides[ride].name, park.rides[ride].tag, 6f) }
    fun jump(r: Int, at: Float, seatNo: Int = seat) { board(r); s = at; scene = -1; seat = seatNo; seatFrom = SEATS[seat]; seatU = 1f; fade = 1f; hold = 0f; leaving = false; speed = PACE[paceO.at]; lineT = 99f }
    /** For film: play the present song from any moment, spring a scare on cue, and put the camera where no seat is. */
    fun cue(at: Float) { (waiting ?: cur)?.let { mix.play(it.score, at, it.gen); cueTo = at } }
    fun spook(i: Int, after: Float) { due[i] = clock + after; rang[i] = false }
    var free: Seat? = null
    fun set(key: String, v: Int) { options.first { it.key == key }.at = v; apply() }
    private fun save() { for (o in options) store.put(o.key, "${o.at}"); store.put("seat", "$seat"); keep(); for ((k, v) in places) store.put("song.$k", v) }
    private fun keep() { list.getOrNull(songO.at)?.let { places[listName] = it.file } }
    private fun find() { songO.at = max(0, list.indexOfFirst { it.file == places[listName] }) }
    /** Changing between the haunted ride and the others changes the song list too. */
    private fun board(r: Int) { keep(); val was = listName; ride = r; due.fill(Float.NaN); rang.fill(false); park.jolt.fill(Park.REST); lull = 0f; if (listName != was) { find(); request() } }
    private fun apply() { mix.music = musicO.at / 10f; mix.effects = fxO.at / 10f }
    private fun request() { val song = list[songO.at.coerceIn(0, list.size - 1)]; asked = song; val g = ++gen; pending = worker.submit<Bound> { val sc = lib.load(song); Bound(sc, figures.map { it.cast(sc) }, g) } }
    /** For tests and film: waits for the song instead of polling for it. */
    fun settle() { pending?.let { val b = it.get(); pending = null; begin(b) } }
    private fun begin(b: Bound) { waiting = b; mix.play(b.score, 0f, b.gen); bad = 0 }
    private fun nextSong() { val n = list.size; val o = songO; o.at = when (orderO.at) { 1 -> { var k = (hashOf(gen) * n).toInt().coerceIn(0, n - 1); if (k == o.at) k = (k + 1) % n; k }; 2 -> o.at; else -> (o.at + 1) % n }; request() }
    private fun hashOf(i: Int): Float { val x = sin(i * 91.7f + clock * 13.1f) * 9631.7f; return x - floor(x) }
    private fun announce(a: String, b: String, sec: Float) { line1 = a; line2 = b; lineT = 0f; lineLen = sec }

    /** heard: the output frame that is reaching the ears as this picture reaches the eyes. */
    fun frame(dt: Float, i: Intent, heard: Double) {
        clock += dt; lineT += dt; music(heard); hands(i); move(dt); frights(); camera(dt, i); draw(); cues(); beds(); write()
    }
    private fun music(heard: Double) {
        pending?.let { f -> if (f.isDone) { pending = null; try { begin(f.get()) } catch (e: Exception) { val why = generateSequence<Throwable>(e) { it.cause }.last().message ?: "unreadable"; announce(asked?.title ?: "That song", why, 5f); if (++bad <= list.size) nextSong() } } }
        val sp = mix.spanAt(heard.toLong()); waiting?.let { w -> if (sp.gen == w.gen) { cur = w; waiting = null; figures.forEachIndexed { k, f -> f.v = w.casts[k] }; cueTo = 0f; if (!open) announce(w.score.title, w.score.by, 5f) } }
        val c = cur ?: return; if (sp.gen == c.gen) { songT = mix.songTime(sp, heard) - syncO.at * .025f; if (songT > c.score.length && pending == null && waiting == null) nextSong() }
    }
    private fun hands(i: Intent) {
        if (i.back) { if (open) shut() else { open = true; row = 0; held = false; keep(); lib.rescan(); find(); mix.fx(Fx.OPEN, .5f) }; return }
        if (!open) { if (i.stepX != 0) sit((seat + i.stepX + SEATS.size) % SEATS.size); if (i.tap || i.centre) { recentre(); if (clock - bell > .8f) { mix.fx(Fx.BELL, .4f); bell = clock } }; return }
        val rows = options.size + actions.size; val d = if (i.stepX != 0) i.stepX else -i.stepY
        if (i.centre) { recentre(); return }
        if (d != 0) { if (held) { val o = options[row]; val n = o.say().size; val was = o.at; o.at = (o.at + d + n) % n; if (o.at != was) change(o) } else row = (row + d + rows) % rows; mix.fx(Fx.TICK, .4f) }
        if (i.tap) { if (row < options.size) { val o = options[row]; if (o.say().size == 2) { o.at = 1 - o.at; change(o) } else { held = !held; if (!held) finish(o) }; mix.fx(Fx.TICK, .5f, 0f, 1.3f) } else when (row - options.size) { 0 -> { recentre(); shut() }; 1 -> shut(); else -> { save(); quit() } } }
    }
    private fun change(o: Option) { apply(); if (o === fxO) mix.fx(Fx.DRIP, 1f); if (o !== songO && o !== rideO) save() }
    private fun finish(o: Option) { if (o === songO && list.getOrNull(o.at)?.file != asked?.file) request(); if (o === rideO) { val r = max(0, rideO.at - 1); if (rideO.at > 0 && r != ride) { leaving = true } }; save() }
    private fun shut() { if (held) finish(options[row]); held = false; open = false; save(); mix.fx(Fx.CLOSE, .5f) }
    private fun sit(n: Int) { val u = smooth(seatU); val a = seatFrom; val b = SEATS[seat]; seatFrom = Seat("", lerp(a.x, b.x, u), lerp(a.y, b.y, u), lerp(a.z, b.z, u), lerp(a.pitch, b.pitch, u)); seat = n; seatU = 0f; mix.fx(Fx.SEAT, .55f); if (wordsO.at == 1) announce(SEATS[n].name, "", 1.8f); store.put("seat", "$n") }

    private fun move(dt: Float) {
        val r = park.rides[ride]; seatU = min(1f, seatU + dt / .85f); val beat = cur?.score?.pulse?.ring(songT, .25f) ?: 0f; val slope = r.track.slope(s)
        if (open && !leaving) { speed = approach(speed, 0f, 3f, dt) } else if (hold > 0) { hold -= dt; if (hold <= 0) mix.fx(Fx.BELL, .4f) } else { val want = PACE[paceO.at] * (if (r.haunted && park.jolt.any { it in -.7f..2f }) .5f else 1f) * (1 + .14f * beat) + (if (slope < -.04f) -slope * 7.5f else 0f) - (if (slope > .05f) .12f else 0f); speed = approach(speed, want, if (slope < -.04f) 1.9f else 1.1f, dt) }
        val was = s; s += speed * dt; fade = approach(fade, if (leaving || s > r.track.length - 1.3f) 0f else 1f, if (leaving) 5f else 1.6f, dt)
        for (q in r.slides) { if (was < q - 1.6f && s >= q - 1.6f) mix.fx(Fx.WHOOSH, .8f); if (was < q + 5.2f && s >= q + 5.2f) { mix.fx(Fx.SPLASH, .85f); splash = 0f } }; splash += dt
        if (r.haunted) { creak += speed * dt; if (creak > 7.5f) { creak = 0f; mix.fx(Fx.CREAK, .3f, sin(clock)) } }
        if (slope > .08f && r.water) { chain += speed * dt; if (chain > .34f) { chain = 0f; mix.fx(Fx.CHAIN, .22f) } }
        if (s >= r.track.length || leaving && fade < .03f) { board(if (rideO.at == 0) (ride + 1) % park.rides.size else rideO.at - 1); s = 0f; scene = -1; speed = 0f; hold = 1.2f; leaving = false; fade = 0f; guide = 0f; announce(park.rides[ride].name, park.rides[ride].tag, 6f) }
        val k = r.scenes.indexOfLast { it.s <= s + 2f }; if (k != scene) { scene = k; if (k >= 0 && !open) { if (wordsO.at == 1 && lineT > 1.5f) announce(r.scenes[k].name, "", 3f); if (s > 5f) mix.fx(Fx.SWISH, .3f) } }
    }
    /** A scare waits for the next bar line, or the next beat in a slow tune, so the sting, the music and the spring are one event. The lights and the band sink a little first, which is also fair warning. */
    private fun frights() {
        val r = park.rides[ride]; lull = 0f; if (!r.haunted) return; val sc = cur?.score ?: return
        for ((i, q) in r.scares.withIndex()) {
            if (due[i].isNaN()) { if (scareO.at == 1 && !open && s >= q.s && s < q.s + 1.2f) { fun next(b: Voice): Float { val k = b.last(songT + .8f) + 1; return if (k < b.size) b.on[k] - songT else 9f }
                val gap = next(sc.bar).takeIf { it < 2.6f } ?: next(sc.pulse).takeIf { it < 2.6f } ?: .9f; due[i] = clock + gap; rang[i] = false }; park.jolt[i] = Park.REST; continue }
            val u = clock - due[i]; park.jolt[i] = u; if (u < 0f) lull = max(lull, smooth((u + .9f) / .7f)) else if (u < .25f) lull = max(lull, 1 - u / .25f)
            if (!rang[i] && u > -.6f) { rang[i] = true; val f = r.figures.first { it.name == q.figure }; val az = wrap(viewYaw - atan2(-(f.wx - view.eye[0]), -(f.wz - view.eye[2])), TAU); for ((x, g) in q.sounds) mix.fx(x, g, az * .7f, 1f, songT + syncO.at * .025f - u) }
        }
    }
    private var splash = 99f; private var vy = 0f; private var vyaw = 0f; private var vpitch = 0f; private var roll = 0f; private val head = Stack(); private var viewYaw = 0f
    private fun camera(dt: Float, i: Intent) {
        val r = park.rides[ride]; val tr = r.track; val u = smooth(seatU); val b = free ?: SEATS[seat]; val a = free ?: seatFrom; val lift = .45f * sin(PI.toFloat() * u) * (if (seatU < 1f) 1 else 0); val x = lerp(a.x, b.x, u); val y = lerp(a.y, b.y, u) + lift; val z = lerp(a.z, b.z, u); val pitch = lerp(a.pitch, b.pitch, u)
        val bob = if (r.water) .022f * sin(clock * 1.35f) + .03f * exp(-splash) * sin(splash * 9) * 3 else .008f * sin(s * 11f); vy = tr.y(s) + (if (r.water) .02f else -.02f) + bob; vyaw = tr.yaw(s); vpitch = approach(vpitch, tr.slope(s) * .85f, 5f, dt); roll = if (r.water) .013f * sin(clock * .95f) else -.35f * wrap(tr.yaw(s + 1.5f) - vyaw, TAU) * .3f
        if (viewO.at == 1) guided(dt) else { guideTo = 0f }; guide = approach(guide, guideTo, 1.15f, dt)
        // The comfort rule: the horizon keeps only part of the boat's pitch and none of its roll
        head.reset(); head.move(tr.x(s), vy, tr.z(s)); head.ry(vyaw); head.rx(vpitch); val m = head.array; val back = b.z > 3f || seatU < 1f && a.z > 3f
        if (back && z > 2.6f) { val q = s - z; view.eye[0] = tr.x(q) + cos(tr.yaw(q)) * x; view.eye[1] = lerp(tr.y(q), vy, .3f) + y; view.eye[2] = tr.z(q) - sin(tr.yaw(q)) * x } else { view.eye[0] = head.px(x, y, z); view.eye[1] = head.py(x, y, z); view.eye[2] = head.pz(x, y, z) }
        view.lamp[0] = head.px(0f, 1.6f, -2.0f); view.lamp[1] = head.py(0f, 1.6f, -2.0f); view.lamp[2] = head.pz(0f, 1.6f, -2.0f)
        head.reset(); head.ry(vyaw + guide); head.rx(vpitch * .55f + pitch); val h = if (viewO.at == 2) NEUTRAL else i.basis
        for (c in 0..2) { val o = if (c == 0) view.right else if (c == 1) view.up else view.back; for (k in 0..2) o[k] = m[k * 4] * h[c * 3] + m[k * 4 + 1] * h[c * 3 + 1] + m[k * 4 + 2] * h[c * 3 + 2] }
        viewYaw = atan2(-view.back[0], -view.back[2]); view.tanY = if (lensO.at == 1) .162f else .315f; view.sep = floatArrayOf(0f, .034f, .062f, .092f)[depthO.at]; view.focus = 4.2f
        val c = COLORS[colorO.at]; view.tint[0] = c[0]; view.tint[1] = c[1]; view.tint[2] = c[2]; view.sat = c[3]; view.gain = c[4] * floatArrayOf(.5f, .72f, 1f, 1.25f, 1.55f)[lightO.at]; view.glow = if (glowO.at == 0) .5f else 1f; view.fade = fade * (if (open) .3f else 1f) * (1 - .4f * lull); view.pool = if (r.water) tr.y(s) else -99f; view.boat[0] = tr.x(s); view.boat[1] = tr.z(s); view.boat[2] = -sin(vyaw); view.boat[3] = -cos(vyaw); view.boat[4] = (speed / 1.1f).coerceIn(0f, 1.6f); view.beat = cur?.score?.pulse?.ring(songT, .3f) ?: 0f
    }
    /** Turns the seat gently towards whichever nearby figure is busiest, and stays with it a while. */
    private fun guided(dt: Float) {
        val r = park.rides[ride]; for ((i, q) in r.scares.withIndex()) if (park.jolt[i] in -.8f..2f) { val f = r.figures.first { it.name == q.figure }; guideTo = (wrap(atan2(-(f.wx - view.eye[0]), -(f.wz - view.eye[2])) - vyaw, TAU) * .9f).coerceIn(-1.1f, 1.1f); guideT = .4f; return }
        guideT -= dt; if (guideT > 0) return; var best = 0f; var yaw = 0f
        for (f in r.figures) { if (f.reach < 1.35f || f.v.isEmpty() || abs(f.x) < 1.6f) continue; val d = wrap(f.s - s, r.track.length); if (d < 2.4f || d > 12f) continue; val a = wrap(atan2(-(f.wx - view.eye[0]), -(f.wz - view.eye[2])) - vyaw, TAU); val w = exp(-(d - 6.5f).pow(2) / 14f) * (.4f + f.v[0].ring(songT, .8f)) * (.6f + f.reach * .2f) * (1 - .3f * abs(a)); if (w > best) { best = w; yaw = a } }
        guideTo = (yaw * .85f).coerceIn(-1.1f, 1.1f); guideT = if (best > 0) 2.6f else .5f
    }
    private fun draw() {
        val b = bench; val v = view; b.pool = v.pool; val fwd = floatArrayOf(-v.back[0], -v.back[1], -v.back[2]); b.begin(v.eye, v.right, v.up, fwd, v.tanY * sqrt(1 + v.aspect * v.aspect) * 1.08f); b.t = songT; b.clock = clock; val c = cur ?: return; val r = park.rides[ride]; val len = r.track.length
        for (f in r.figures) { val d = wrap(f.s - s, len); if (d > 27f || d < -21f) continue; if (!b.sees(f.wx, f.wy + .8f, f.wz, f.reach + 1.2f)) continue; b.fade = smooth((27f - d) / 7f) * smooth((d + 21f) / 6f); b.m.reset(); b.m.move(f.wx, f.wy, f.wz); b.m.ry(f.yaw); if (f.size != 1f) b.m.size(f.size, f.size, f.size); f.draw(b, f.v) }
        b.fade = 1f; b.m.reset(); park.heavens(b, c.sky, if (r.water) .55f else if (r.haunted) .4f else 1f); airs(b, c.sky, r); boat(b, c.score, c.lead, r); lights(b)
    }
    /** Fireflies wander beside every ride, a few to each stretch of track, and brighten together with the bells. Each tour also has its own weather. */
    private fun airs(b: Bench, bells: Voice, r: Ride) {
        val tr = r.track; val first = floor((s - 15f) / 2.1f).toInt(); val last = floor((s + 21f) / 2.1f).toInt(); val ring = bells.ring(songT, .7f); flies = 0
        for (c in first..last) for (j in 0..2) { val id = Math.floorMod(c, floor(tr.length / 2.1f).toInt()) * 3 + j; val h1 = hash(id, 11); val h2 = hash(id, 12); val h3 = hash(id, 13); val at = c * 2.1f + 2.1f * h1 + .7f * sin(clock * .31f + h2 * 40); val lat = (if (h3 < .5f) -1 else 1) * (1.15f + 2.6f * h2) + .55f * sin(clock * .43f + h1 * 50); val a = tr.yaw(at); val y = tr.y(at) + .45f + 1.7f * h3 + .28f * sin(clock * .57f + h1 * 30)
            val glow = max(0f, sin(clock * (.75f + .5f * h1) + h2 * 60)).pow(2); val p = .16f + .75f * glow + .5f * ring * (if ((id + bells.last(songT)) % 3 == 0) 1f else .25f); val x = tr.x(at) + cos(a) * lat; val z = tr.z(at) - sin(a) * lat; val col = if (r.list == "arcade") PASTEL[id % 8] else if (id % 5 == 0) 0xC8F0A0 else 0xF0EC90
            b.haloAt(x, y, z, .19f, col, .42f * p); b.haloAt(x, y, z, .05f, 0xFFFFD8, 1.2f * p); flies++ }
        if (r.weather.isEmpty()) return; val e = view.eye; val n = if (r.weather == "snow") 120 else 46; val box = 13f; val drop = when (r.weather) { "snow" -> .55f; "bits" -> -.4f; else -> .33f }
        for (i in 0 until n) { val h1 = hash(i, 21); val h2 = hash(i, 22); val h3 = hash(i, 23); val sway = .35f * sin(clock * (.6f + .5f * h1) + i); val x = e[0] + wrap(h1 * box + sway - e[0], box); val z = e[2] + wrap(h2 * box + .3f * sin(clock * .5f + i * 2) - e[2], box); val y = e[1] + wrap(h3 * 6f - clock * drop * (.7f + .6f * h2) - e[1], 6f); val c = when (r.weather) { "snow" -> 0xE0ECFA; "blossom" -> 0xF8C0D0; "marigold" -> 0xF8A850; else -> PASTEL[i % 8] }; val d = hypot(x - e[0], z - e[2]); if (d > .9f) b.haloAt(x, y, z, if (r.weather == "snow") .035f + .02f * h1 else .05f, c, .75f * smooth((6.4f - d) / 2f)) }
    }
    var flies = 0; private set
    private fun boat(b: Bench, sc: Score, lead: Voice, r: Ride) {
        val m = b.m; m.reset(); m.move(r.track.x(s), vy, r.track.z(s)); m.ry(vyaw); m.rx(vpitch); m.rz(roll); b.toy(box[r.vehicle]); val p = sc.pulse; val beat = p.ring(songT, .35f); val sw = sin(p.count(songT) * PI.toFloat())
        b.at(0f, .87f, -2.43f, 0f, .6f) { m.rz(.16f * sw); b.toy(box["lamp"], 0xffffff, .1f + .2f * beat); b.halo(0f, -.22f, 0f, .6f, WARM, .2f + .14f * beat) }
        val o = lead.held(songT); val e = view.eye
        for (k in RIDERS.indices) { val q = RIDERS[k]; val wx = m.px(q[0], 1f, q[1]); val wy = m.py(q[0], 1f, q[1]); val wz = m.pz(q[0], 1f, q[1]); if (hypot(hypot(wx - e[0], wz - e[2]), wy - e[1]) < .85f || free == null && abs(q[0] - SEATS[seat].x) < .42f && abs(q[1] - SEATS[seat].z) < .8f) continue
            b.at(q[0], .45f, q[1], PI.toFloat(), .82f) { val tint = PASTEL[k * 3 % 8]; val nod = .05f * p.strike(songT); b.toy(box["acorn.body"], tint); b.part(box["acorn.armR"], -.5f - .35f * beat); b.part(box["acorn.armL"], -.5f - .35f * beat); b.part(box["acorn.key"], rz = p.count(songT) * .8f); b.joint(box["acorn.head"], nod, .45f * sin(clock * .23f + k * 2), .1f * sw * (if (k % 2 == 0) 1 else -1)) { b.toy(box["acorn.head"]); b.at(0f, .592f, .158f) { m.size(1f - .25f * o, 1f + 1.7f * o, 1f); b.toy(box["acorn.mouth"]) } } } }
    }
    /** The six strongest nearby halos are mirrored in the water. */
    private fun lights(b: Bench) { val l = view.lights; l.fill(0f); val used = FloatArray(6); var i = 0; while (i < b.gn) { val o = i * 9; val d = b.glow; if (d[o + 3] == -1f && d[o + 4] == -1f && d[o + 8] == 0f && i + 2 < b.gn && d[o + 22] == 1f) { val x = (d[o] + d[o + 18]) / 2; val y = (d[o + 1] + d[o + 19]) / 2; val z = (d[o + 2] + d[o + 20]) / 2; val p = d[o + 5] + d[o + 6] + d[o + 7]; val dist = hypot(x - b.ex, z - b.ez); val w = p / (2.5f + dist); var k = 0; for (j in 1..5) if (used[j] < used[k]) k = j; if (w > used[k]) { used[k] = w; val q = k * 7; l[q] = x; l[q + 1] = y; l[q + 2] = z; l[q + 3] = d[o + 5]; l[q + 4] = d[o + 6]; l[q + 5] = d[o + 7]; l[q + 6] = 1f } }; i += 6 } }
    /** Effects tied to notes are ordered ahead of time, so the mixer can place each on its exact sample. */
    private fun cues() {
        val c = cur ?: return; if (open) { cueTo = songT + .7f; return }; val raw = songT + syncO.at * .025f; val to = raw + .7f; if (to < cueTo - 1.5f) cueTo = raw; if (to <= cueTo) return; val from = max(cueTo, raw + .3f); val r = park.rides[ride]
        for (f in r.figures) { val q = f.cue ?: continue; val d = hypot(f.wx - view.eye[0], f.wz - view.eye[2]); if (d > 15f || f.v.size <= q.voice) continue; val v = f.v[q.voice]; var i = v.last(from) + 1; while (i < v.size && v.on[i] <= to) { if (v.on[i] > from && i % q.every == 0) mix.fx(q.fx, q.gain * (1 - d / 15f).pow(1.3f) * v.vel[i], wrap(viewYaw - atan2(-(f.wx - view.eye[0]), -(f.wz - view.eye[2])), TAU), q.pitch, v.on[i]); i++ } }
        cueTo = to
    }
    private fun beds() { val r = park.rides[ride]; val v = (speed / 1.2f).coerceIn(0f, 2f); mix.waterLevel = if (r.water) (.16f + .1f * v) * fade else 0f; mix.nightLevel = (if (r.vehicle == "boat.comet") .05f else if (r.haunted) .06f else .1f) * fade; mix.windLevel = if (r.haunted) .22f * fade else 0f; mix.railLevel = if (r.water) 0f else (if (r.haunted) .08f else .15f) * min(1f, v) * fade; mix.railRate = (.6f + .5f * v).coerceIn(.5f, 1.8f); mix.duck = (if (open) .75f else 1f) * (1 - .6f * lull) }
    private fun write() {
        val key = if (open) "o$row$held${options.joinToString { "${it.at}" }}$ride.${lib.count}" else "$line1|$line2"; hud.alpha = if (open) 1f else if (wordsO.at == 0 && line2.isEmpty()) 0f else smooth(lineT / .4f) * smooth((lineLen - lineT) / .7f)
        if (key == hudKey) return; hudKey = key; hud.texts.clear(); hud.boxes.clear(); hud.stamp++; val warm = 0xFFEAD9B8.toInt(); val dim = 0xFFA89C88.toInt()
        if (!open) { hud.text(line1, 320f, if (line2.isEmpty()) 440f else 428f, 24f, warm, 1, true); if (line2.isNotEmpty()) hud.text(line2, 320f, 452f, 17f, dim, 1); return }
        hud.box(70f, 44f, 500f, 392f, 0xE60A0D12.toInt(), 22f); hud.text("Lanternwake", 100f, 84f, 25f, warm, 0, true); hud.text("${row + 1} of ${options.size + actions.size}", 540f, 84f, 16f, dim, 2)
        val n = options.size + actions.size; val first = (row - 3).coerceIn(0, n - 7); for (k in 0..6) { val j = first + k; val y = 128f + k * 40f; val on = j == row; if (on) hud.box(86f, y - 27f, 468f, 38f, if (held) 0xFF5A4322.toInt() else 0xFF26303A.toInt()); val col = if (on) warm else dim
            if (j < options.size) { val o = options[j]; val say = o.say(); var t = say.getOrElse(o.at) { "" }; if (t.length > 27) t = t.take(26).trimEnd() + "…"; hud.text(o.label, 100f, y, 20f, col, 0, on); hud.text(if (on && held) "‹ $t ›" else t, 540f, y, 20f, if (on && held) 0xFFFFD890.toInt() else col, 2, on) } else hud.text(actions[j - options.size], 100f, y, 20f, col, 0, on) }
        hud.text(if (held) "Slide to change   ·   tap to set" else "Slide to choose   ·   tap to change   ·   double tap to ride", 320f, 419f, 15f, dim, 1)
    }
    companion object { val PACE = floatArrayOf(.68f, 1.0f, 1.45f); val NEUTRAL = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f); val RIDERS = arrayOf(floatArrayOf(.4f, -.62f), floatArrayOf(-.4f, .28f), floatArrayOf(.38f, .3f), floatArrayOf(0f, 1.1f))
        val COLORS = arrayOf(floatArrayOf(1f, .88f, .70f, .9f, 1.12f), floatArrayOf(.78f, .9f, 1f, .6f, 1.05f), floatArrayOf(1f, .97f, .92f, 1.08f, 1.12f), floatArrayOf(1f, .96f, .88f, 1.15f, 1.6f)) }
}
