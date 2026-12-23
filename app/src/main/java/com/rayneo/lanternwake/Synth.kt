package com.rayneo.lanternwake

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

/** Sound effects, all made here from noise and sines. Energy sits in 0.8-4 kHz, where the temple speakers can be heard. */
enum class Fx { BELL, SEAT, CREAK, SWISH, WHOOSH, SPLASH, TICK, OPEN, CLOSE, HOOT, PUFF, CANNON, BUBBLE, RATCHET, WHISTLE, CRACKLE, WHALE, STAMP, CLACK, FLAP, CHAIN, DRIP, STING, GIGGLE, BOING, SLAM, FLUTTER, BOO, TOCK, BONE, COIN, BLIP, GONG, SHAKER, SQUEAK }

class Clips(private val sr: Int) {
    private val seeds = object : ThreadLocal<Random>() { override fun initialValue() = Random(77) }; private val rnd: Random get() = seeds.get()!!
    private fun make(sec: Float, f: (Float, Int) -> Float): FloatArray { val n = (sec * sr).toInt(); val a = FloatArray(n) { f(it / sr.toFloat(), it) }; val fade = min(n / 4, sr / 100); for (i in 0 until fade) a[n - 1 - i] *= i / fade.toFloat(); return a }
    private fun FloatArray.level(p: Float): FloatArray { val m = maxOf { abs(it) }.coerceAtLeast(1e-6f); for (i in indices) this[i] *= p / m; return this }
    private fun FloatArray.add(b: FloatArray, at: Float = 0f, g: Float = 1f): FloatArray { val o = (at * sr).toInt(); for (i in b.indices) if (i + o < size) this[i + o] += b[i] * g; return this }
    /** Noise through a moving two-pole band-pass. */
    private fun air(sec: Float, f: (Float) -> Float, q: Float, env: (Float) -> Float): FloatArray { var l = 0f; var b = 0f; return make(sec) { t, _ -> val w = 2 * sin(PI.toFloat() * min(f(t), sr * .16f) / sr); val x = rnd.nextFloat() * 2 - 1; val h = x - l - b / q; b += w * h; l += w * b; b * env(t) } }
    private fun tones(sec: Float, vararg p: FloatArray) = make(sec) { t, _ -> var v = 0f; for (a in p) v += a[1] * exp(-t / a[2]) * sin(TAU * a[0] * t); v * min(1f, t * 900) }
    private fun glide(sec: Float, f: (Float) -> Float, env: (Float) -> Float, harm: Float = .25f): FloatArray { var ph = 0f; return make(sec) { t, _ -> ph = (ph + f(t) / sr) % 1f; (sin(TAU * ph) + harm * sin(2 * TAU * ph) + harm * .5f * sin(3 * TAU * ph)) * env(t) } }
    private fun bump(t: Float, a: Float, d: Float) = min(1f, t / a) * exp(-max(0f, t - a) / d)
    val fx: Array<FloatArray> = arrayOfNulls<FloatArray>(Fx.entries.size).let { a -> java.util.stream.IntStream.range(0, a.size).parallel().forEach { a[it] = build(Fx.entries[it]) }; Array(a.size) { a[it]!! } }
    private fun build(k: Fx): FloatArray = when (k) {
        Fx.BELL -> tones(1.9f, floatArrayOf(1320f, 1f, .7f), floatArrayOf(2640f, .5f, .4f), floatArrayOf(3564f, .35f, .25f), floatArrayOf(660f, .4f, .9f)).let { it.add(it.copyOf(), .24f, .8f) }.level(.6f)
        Fx.SEAT -> air(.42f, { 900f + 900 * it }, 2.2f) { t -> bump(t, .05f, .09f) }.level(.4f).add(tones(.35f, floatArrayOf(1568f, .5f, .12f), floatArrayOf(3136f, .2f, .06f)), .14f, .55f).level(.5f)
        Fx.CREAK -> { var ph = 0f; make(.7f) { t, _ -> ph += (46 + 26 * sin(t * 9)) / sr; val c = ph % 1f; exp(-c * 14) * sin(TAU * (1180 + 260 * sin(t * 7)) * c / 46) * sin(PI.toFloat() * t / .7f) }.level(.3f) }
        Fx.SWISH -> air(.9f, { 1100 + 1900 * sin(PI.toFloat() * it / .9f) }, 1.1f) { t -> sin(PI.toFloat() * t / .9f).pow(2) }.level(.36f)
        Fx.WHOOSH -> air(1.9f, { 700 + 2100 * smooth(it / 1.3f) }, 1.3f) { t -> smooth(t / 1.1f) * exp(-max(0f, t - 1.2f) / .25f) }.level(.6f)
        Fx.SPLASH -> air(1.7f, { 3200 - 1300 * smooth(it) }, .8f) { t -> bump(t, .02f, .38f) }.level(.6f).also { a -> repeat(16) { a.add(drop(1300 + rnd.nextFloat() * 1900), .12f + rnd.nextFloat() * 1.1f, .16f) } }.level(.7f)
        Fx.TICK -> tones(.09f, floatArrayOf(2093f, 1f, .02f), floatArrayOf(4186f, .3f, .01f)).level(.3f)
        Fx.OPEN -> tones(.7f, floatArrayOf(1046f, 1f, .2f)).add(tones(.5f, floatArrayOf(1318f, 1f, .2f)), .07f).add(tones(.5f, floatArrayOf(1568f, 1f, .25f)), .14f).level(.4f)
        Fx.CLOSE -> tones(.6f, floatArrayOf(1568f, 1f, .15f)).add(tones(.4f, floatArrayOf(1046f, 1f, .2f)), .09f).level(.4f)
        Fx.HOOT -> glide(.75f, { if (it < .22f) 830f else 880 - 90 * it }, { t -> bump(t, .04f, .07f) + if (t > .26f) bump(t - .26f, .06f, .16f) else 0f }, .3f).level(.42f)
        Fx.PUFF -> air(.4f, { 2100 - 1200 * it }, .8f) { t -> bump(t, .012f, .09f) }.level(.3f)
        Fx.CANNON -> glide(.9f, { 160 + 420 * exp(-it * 26) }, { t -> bump(t, .003f, .16f) }, .5f).level(.6f).add(air(.7f, { 1900 - 1100 * smooth(it * 3) }, .7f) { t -> bump(t, .002f, .11f) }.level(.9f)).level(.8f)
        Fx.BUBBLE -> FloatArray((.7f * sr).toInt()).also { a -> repeat(5) { i -> a.add(drop(900f + 240 * i + rnd.nextFloat() * 200), .02f + i * .1f, .8f) } }.level(.36f)
        Fx.RATCHET -> tones(.07f, floatArrayOf(1750f, 1f, .008f), floatArrayOf(2900f, .8f, .005f)).add(air(.05f, { 2600f }, 1.5f) { t -> exp(-t / .006f) }, 0f, 2f).level(.3f)
        Fx.WHISTLE -> glide(.75f, { 1100 + 1700 * smooth(it / .75f) }, { t -> smooth(t / .1f) * smooth((.75f - t) / .15f) * .8f }, .12f).level(.2f)
        Fx.CRACKLE -> air(1.1f, { 2400f }, .7f) { t -> bump(t, .004f, .09f) }.level(.7f).also { a -> repeat(34) { a.add(tones(.03f, floatArrayOf(2200 + rnd.nextFloat() * 1800, 1f, .005f)), .1f + rnd.nextFloat().pow(1.4f) * .85f, .2f + .2f * rnd.nextFloat()) } }.level(.5f)
        Fx.WHALE -> glide(2f, { 760 + 330 * sin(it * 2.2f) + 14 * sin(it * 33) }, { t -> sin(PI.toFloat() * t / 2f).pow(2) }, .4f).level(.3f)
        Fx.STAMP -> tones(.14f, floatArrayOf(920f, 1f, .02f), floatArrayOf(410f, 1f, .04f)).add(air(.08f, { 1500f }, .9f) { t -> exp(-t / .015f) }, 0f, 1.5f).level(.5f)
        Fx.CLACK -> tones(.1f, floatArrayOf(1480f, 1f, .016f), floatArrayOf(2350f, .7f, .011f)).add(tones(.06f, floatArrayOf(1720f, 1f, .014f)), .035f, .7f).level(.42f)
        Fx.FLAP -> air(.2f, { 1300f }, .9f) { t -> bump(t, .02f, .035f) }.level(.22f)
        Fx.CHAIN -> tones(.12f, floatArrayOf(1240f, 1f, .016f), floatArrayOf(3010f, .7f, .02f), floatArrayOf(4100f, .4f, .014f)).level(.3f)
        Fx.DRIP -> drop(1750f).level(.26f)
        Fx.STING -> make(1.3f) { t, _ -> var v = 0f; for ((i, f) in floatArrayOf(622f, 880f, 932f, 1245f, 1319f).withIndex()) { val a = TAU * f * t * (1 + .002f * sin(t * 38 + i)); v += sin(a) + .5f * sin(2 * a) + .3f * sin(3 * a) }; v * bump(t, .02f, .24f) }.level(.5f)
        Fx.GIGGLE -> glide(1.15f, { val q = it * 7.5f; 760f + 210f * (1 - q % 1f) + 60f * (q.toInt() % 3) }, { t -> val q = t * 7.5f; exp(-(q % 1f) * 3.2f) * min(1f, (q % 1f) * 14) * smooth((1.15f - t) * 3) }, .55f).level(.4f)
        Fx.BOING -> glide(1.1f, { 520f + 420f * exp(-it * 3) * (1 + .5f * sin(it * 52)) }, { t -> bump(t, .006f, .3f) }, .6f).level(.5f)
        Fx.SLAM -> glide(.5f, { 210 + 500 * exp(-it * 40) }, { t -> bump(t, .002f, .07f) }, .5f).level(.6f).add(air(.4f, { 1700 - 900 * smooth(it * 4) }, .8f) { t -> bump(t, .002f, .05f) }.level(.7f)).add(air(.5f, { 1250f + 500 * it }, 6f) { t -> bump(t, .05f, .14f) }.level(.25f), .06f).level(.65f)
        Fx.FLUTTER -> air(1.9f, { 1500 + 500 * sin(it * 5) }, .9f) { t -> (.25f + .75f * abs(sin(t * 41))) * smooth(t / .12f) * smooth((1.9f - t) / 1.1f) }.level(.36f).also { a -> repeat(7) { a.add(glide(.09f, { x -> 3300 - 5000 * x }, { t -> bump(t, .01f, .02f) }, .1f), rnd.nextFloat() * 1.4f, .13f) } }
        Fx.BOO -> glide(1.7f, { 430f + 260f * smooth(it / .22f) - 190f * smooth((it - .5f) / 1.1f) + 11 * sin(it * 34) }, { t -> bump(t, .05f, .5f) }, .85f).add(air(1.4f, { 1300 - 400 * it }, 1.2f) { t -> bump(t, .06f, .3f) }.level(.35f)).level(.5f)
        Fx.COIN -> { var ph = 0f; make(.42f) { t, _ -> ph = (ph + (if (t < .07f) 1175f else 1760f) / sr) % 1f; (if (ph < .5f) 1f else -1f) * exp(-max(0f, t - .07f) / .1f) }.level(.24f) }
        Fx.BLIP -> { var ph = 0f; make(.1f) { t, _ -> ph = (ph + (880f + 5200 * t) / sr) % 1f; (if (ph < .25f) 1f else -1f) * exp(-t / .035f) }.level(.2f) }
        Fx.GONG -> tones(2.4f, floatArrayOf(412f, .8f, .8f), floatArrayOf(873f, 1f, .6f), floatArrayOf(1296f, .8f, .4f), floatArrayOf(1810f, .5f, .3f), floatArrayOf(2467f, .3f, .15f)).level(.45f)
        Fx.SHAKER -> air(.13f, { 5200f }, .8f) { t -> bump(t, .03f, .025f) }.level(.25f)
        Fx.SQUEAK -> glide(.22f, { 1500f + 900 * sin(it * 15) }, { t -> bump(t, .02f, .06f) }, .3f).level(.24f)
        Fx.TOCK -> tones(.08f, floatArrayOf(1240f, 1f, .01f), floatArrayOf(2110f, .5f, .007f)).level(.34f)
        Fx.BONE -> tones(.3f, floatArrayOf(1180f, 1f, .035f), floatArrayOf(3190f, .5f, .018f), floatArrayOf(5700f, .2f, .009f)).level(.36f)
    }
    private fun drop(f: Float) = glide(.13f, { f * (1 + it * 5) }, { t -> bump(t, .004f, .026f) }, .05f)
    // Percussion for the band
    val kick = glide(.4f, { 62 + 190 * exp(-it * 32) }, { t -> bump(t, .002f, .11f) }, .55f).add(air(.03f, { 1700f }, 1f) { t -> exp(-t / .005f) }, 0f, 1.4f).level(.95f)
    val snare = air(.32f, { 2300f }, .7f) { t -> exp(-t / .055f) }.level(.8f).add(tones(.16f, floatArrayOf(196f, 1f, .035f), floatArrayOf(331f, .7f, .025f)), 0f, .4f).level(.8f)
    val side = tones(.09f, floatArrayOf(1660f, 1f, .012f), floatArrayOf(820f, .7f, .014f)).level(.7f)
    val hat = air(.09f, { 6800f }, 1.2f) { t -> exp(-t / .016f) }.level(.5f)
    val crash = metal(2.1f, .5f); val ride = metal(1.1f, .2f).add(tones(.6f, floatArrayOf(3520f, 1f, .16f)), 0f, .12f).level(.6f)
    val triangle = tones(1.1f, floatArrayOf(2637f, .6f, .3f), floatArrayOf(4710f, .8f, .4f), floatArrayOf(6320f, .4f, .2f)).level(.5f)
    /** A shake of sleigh bells. */
    val jingle = tones(.32f, floatArrayOf(4350f, 1f, .07f), floatArrayOf(5120f, .9f, .06f), floatArrayOf(6240f, .7f, .05f), floatArrayOf(3620f, .5f, .05f)).level(.5f)
    private fun metal(sec: Float, d: Float): FloatArray { val f = floatArrayOf(2050f, 3110f, 3730f, 4470f, 5230f, 6890f); val a = air(sec, { 5400f }, .6f) { t -> bump(t, .004f, d) }.level(1f); return a.add(make(sec) { t, _ -> var v = 0f; for (q in f) v += sin(TAU * q * t + 2.4f * sin(TAU * q * .37f * t)); v * bump(t, .003f, d * .6f) }.level(.45f)).level(.75f) }
    /** Seamless beds: water against the hull, night air, and wheels on a rail. */
    val water = loop(6f) { a -> val n = air(7f, { t -> 900 + 380 * sin(t * 1.9f) }, .9f) { t -> .25f + .55f * max(0f, sin(t * TAU / 2f)).pow(3) + .3f * max(0f, sin(t * TAU / 3f + 1)).pow(4) }; a.add(n); repeat(7) { a.add(drop(1100 + rnd.nextFloat() * 1300), rnd.nextFloat() * 5.5f, .5f * n.maxOf { x -> abs(x) }) } }
    val night = loop(8f) { a -> a.add(air(9f, { t -> 1250 + 350 * sin(t * .8f) }, 1.4f) { t -> .5f + .3f * sin(t * TAU / 4) }.level(.35f)); repeat(9) { i -> val f = 3000f + 340 * (i % 3); for (k in 0..2) a.add(tones(.05f, floatArrayOf(f, 1f, .014f)), .3f + i * .83f + k * .07f, .16f) } }
    /** A draught that finds the keyholes: haunted ride only. */
    val wind = loop(8f) { a -> a.add(air(9f, { t -> 980 + 330 * sin(t * TAU / 8) + 120 * sin(t * TAU / 2.7f) }, 7f) { t -> .3f + .5f * sin(t * TAU / 8 + 1).pow(2) }.level(.5f)); a.add(air(9f, { 1500f }, .7f) { t -> .3f + .2f * sin(t * TAU / 4) }.level(.12f)) }
    val rail = loop(2f) { a -> a.add(air(3f, { 1100f }, .8f) { 1f }.level(.14f)); for (b in 0..3) for (k in 0..1) a.add(tones(.06f, floatArrayOf(1350f, 1f, .01f), floatArrayOf(2480f, .5f, .007f)), b * .5f + k * .11f, .5f - .2f * k) }
    private fun loop(sec: Float, f: (FloatArray) -> Unit): FloatArray { val x = (.5f * sr).toInt(); val n = (sec * sr).toInt(); val a = FloatArray(n + x); f(a); val o = FloatArray(n) { a[it] }; for (i in 0 until x) { val u = i / x.toFloat(); o[i] = a[i] * u + a[n + i] * (1 - u) }; return o.level(.5f) }
}

/** Band-limited wave tables for the orchestra: one per octave for each timbre. */
private class Tables(sr: Int) {
    val n = 1024; val bank = Array(TIMBRES.size) { k -> Array(9) { o -> val top = min(60, (sr * .42f / (32.7f * 2f.pow(o + 1))).toInt()).coerceAtLeast(1); val t = FloatArray(n + 1); for (h in 1..top) { val a = TIMBRES[k](h); if (a != 0f) for (i in 0..n) t[i] += a * sin(TAU * ((h.toLong() * i) % n) / n) }; val m = t.maxOf { abs(it) }.coerceAtLeast(1e-6f); for (i in t.indices) t[i] /= m; t } }
    companion object {
        private fun hump(h: Int, c: Float, w: Float) = exp(-((h - c) / w).pow(2))
        val TIMBRES = arrayOf<(Int) -> Float>(
            { h -> exp(-(h - 1) * .75f) },                                                  // 0 soft brass
            { h -> (.6f + hump(h, 4f, 3.5f)) * exp(-(h - 1) * .13f) },                      // 1 bright brass
            { h -> 1f / h * (1 + .7f * hump(h, 5f, 2f)) },                                  // 2 strings
            { h -> when (h) { 1 -> 1f; 2 -> .42f; 3 -> .2f; 4 -> .07f; else -> 0f } },        // 3 flute
            { h -> when (h) { 1 -> .8f; 2 -> .8f; 3 -> .35f; 4 -> .6f; 6 -> .3f; 8 -> .4f; 12 -> .14f; else -> 0f } }, // 4 organ
            { h -> hump(h, 2f, 1.3f) + .5f * hump(h, 5f, 1.2f) + .3f / h },                    // 5 choir
            { h -> if (h % 2 == 1) 1f / h else .3f / h },                                    // 6 steam calliope
            { h -> (if (h < 3) 1f else .7f) * exp(-(h - 1) * .24f) },                          // 7 tuba, rich enough for small speakers
            { h -> if (h % 2 == 1) 1f / h else 0f },                                           // 8 square
            { h -> sin(PI.toFloat() * h * .25f) / h },                                          // 9 thin pulse
            { h -> if (h % 2 == 1) (if (h % 4 == 1) 1f else -1f) / (h * h) + .12f / h else 0f }, // 10 triangle, roughened so small speakers find it
            { h -> (.5f + hump(h, 3f, 2.2f)) * exp(-(h - 1) * .1f) / (1 + .12f * h) })                         // 11 plucked strings and fiddle
    }
}

/** Plays a Score exactly to the sample, mixes the effects with it, and remembers what was heard when. */
class Mixer(val sr: Int) {
    private val tables = Tables(sr); val clips = Clips(sr)
    private class V { var on = false; var timbre = 0; var bright = 0; var ph = 0f; var inc = 0f; var env = 0f; var stage = 0; var atk = 0f; var dec = 0f; var sus = 0f; var rel = 0f; var left = 0; var delay = 0; var gl = 0f; var gr = 0f; var glow = 0f; var glowDecay = 0f; var vib = 0f; var age = 0; var bell = false; val bp = FloatArray(4); val bi = FloatArray(4); val ba = FloatArray(4); val bd = FloatArray(4); var oct = 0 }
    private class S { var clip: FloatArray? = null; var pos = 0f; var step = 1f; var delay = 0; var gl = 0f; var gr = 0f }
    private val vs = Array(56) { V() }; private val ss = Array(28) { S() }
    private class Order(val kind: Int, val score: Score? = null, val f: Float = 0f, val clip: FloatArray? = null, val az: Float = 0f, val pitch: Float = 1f, val at: Float = -1f, val gen: Int = 0)
    private val orders = ConcurrentLinkedQueue<Order>()
    @Volatile var music = .8f; @Volatile var effects = .8f
    @Volatile var waterLevel = 0f; @Volatile var railLevel = 0f; @Volatile var nightLevel = 0f; @Volatile var windLevel = 0f; @Volatile var railRate = 1f; @Volatile var duck = 1f
    private var wl = 0f; private var rl = 0f; private var nl = 0f; private var gl = 0f; private var railPos = 0f; private var bed = 0; private var mg = 0f; private var eg = 0f
    var frame = 0L; private set
    private var score: Score? = null; private var songFrame = 0L; private var next = 0; private var playing = false; private var gen = 0
    /** A stretch of output during which one song ran without interruption. */
    class Span(@JvmField val from: Long, @JvmField val song: Long, @JvmField val playing: Boolean, @JvmField val score: Score?, @JvmField val gen: Int)
    @Volatile private var spans = arrayOf(Span(0, 0, false, null, 0))
    fun spanAt(f: Long): Span { val s = spans; for (i in s.indices.reversed()) if (s[i].from <= f) return s[i]; return s[0] }
    fun songTime(s: Span, f: Double) = ((s.song + if (s.playing) f - s.from else 0.0) / sr).toFloat()
    private fun mark(at: Long) { val o = spans; val keep = if (o.size > 11) o.copyOfRange(o.size - 11, o.size) else o; spans = keep + Span(at, songFrame, playing, score, gen) }

    fun play(s: Score, from: Float = 0f, generation: Int = 0) { orders += Order(0, s, from, gen = generation) }
    fun pause(p: Boolean) { orders += Order(1, f = if (p) 1f else 0f) }
    /** With songAt >= 0 the effect lands on that exact moment of the song. */
    fun fx(k: Fx, gain: Float = 1f, az: Float = 0f, pitch: Float = 1f, songAt: Float = -1f) { if (gain > .01f && orders.size < 96) orders += Order(2, f = gain, clip = clips.fx[k.ordinal], az = az, pitch = pitch, at = songAt) }

    private fun sample(clip: FloatArray, gl: Float, gr: Float, step: Float, delay: Int) { var b = ss[0]; var most = -1f; for (s in ss) { if (s.clip == null) { b = s; break }; if (s.pos > most) { most = s.pos; b = s } }; b.clip = clip; b.pos = 0f; b.step = step; b.delay = delay; b.gl = gl; b.gr = gr }
    private fun start(n: Note, delay: Int) {
        val v = (n.vel / 127f).pow(1.25f) * n.gain; val pan = n.pan * .6f; val l = v * sqrt((1 - pan) * .5f); val r = v * sqrt((1 + pan) * .5f)
        if (n.ch == 9) { val c = when (n.pitch) { 35, 36 -> clips.kick; 37, 75, 76, 77, 85, 39 -> clips.side; 38, 40 -> clips.snare; 42, 44, 46, 54, 69, 70 -> clips.hat; 49, 52, 55, 57 -> clips.crash; 51, 53, 59 -> clips.ride; 80, 81 -> clips.triangle; 82, 83 -> clips.jingle; in 41..50 -> clips.kick; else -> clips.side }; val g = when (n.pitch) { 49, 52, 55, 57 -> .5f; 42, 44, 46 -> .3f; 80, 81 -> .45f; 82, 83 -> .34f; else -> .72f } * DRUM; drum(c, l * g, r * g, if (n.pitch in 41..50) 1f + (n.pitch - 41) * .08f else 1f, delay); return }
        var b = vs[0]; var worst = Float.MAX_VALUE; for (x in vs) { if (!x.on) { b = x; break }; val s = x.env * (if (x.stage == 2) .2f else 1f) + x.delay; if (s < worst) { worst = s; b = x } }
        val f = 440f * 2f.pow((n.pitch - 69) / 12f); b.on = true; b.delay = delay; b.ph = (n.pitch * .137f) % 1f; b.inc = f / sr; b.env = 0f; b.stage = 0; b.age = 0; b.left = ((n.off - n.on) * sr).toInt(); b.oct = (ln(f / 32.7f) / ln(2f)).toInt().coerceIn(0, 8); b.bell = false; b.vib = 0f
        fun set(t: Int, bright: Int, a: Float, d: Float, s: Float, rel: Float, g: Float, glow: Float, gd: Float, vib: Float) { b.timbre = t; b.bright = bright; b.atk = 1f / (a * sr); b.dec = exp(-1f / (d * sr)); b.sus = s; b.rel = exp(-1f / (rel * sr)); b.gl = l * g; b.gr = r * g; b.glow = glow * (.5f + .5f * v); b.glowDecay = exp(-1f / (gd * sr)); b.vib = vib }
        when (n.program) {
            in 8..15 -> bell(b, f, l * .5f, r * .5f, 1.1f, 1f, 2.76f, 5.4f, 8.9f); 47 -> bell(b, f, l * 1.15f, r * 1.15f, .8f, 1f, 1.5f, 2.02f, 3.1f)
            in 0..7 -> set(2, 1, .003f, .5f, .12f, .12f, .55f, .7f, .12f, 0f); in 16..20 -> set(4, 4, .012f, 1f, .95f, .07f, .36f, 0f, 1f, .1f); 21, 22, 23, 82 -> set(6, 4, .02f, 1f, .9f, .06f, .42f, .4f, .4f, .5f)
            80 -> set(8, 8, .003f, .22f, .55f, .03f, .30f, 0f, 1f, .25f); 81 -> set(9, 9, .003f, .09f, .25f, .03f, .26f, 0f, 1f, 0f); 87 -> set(10, 10, .003f, .3f, .7f, .03f, .8f, 0f, 1f, 0f)   // chip voices
            24, 25, 105 -> set(2, 11, .003f, .42f, .03f, .16f, .6f, .8f, .08f, 0f); 107, 104, 46 -> set(2, 11, .002f, .7f, .02f, .35f, .62f, .9f, .12f, 0f); 110 -> set(2, 11, .03f, 1.1f, .85f, .09f, .5f, .55f, .8f, .7f)   // guitar, zither, fiddle
            45 -> set(2, 2, .003f, .13f, .02f, .07f, .95f, 0f, 1f, 0f)   // pizzicato
            in 32..39 -> set(7, 7, .006f, .4f, .55f, .07f, .8f, 0f, 1f, 0f); 43, 42 -> set(2, 2, .04f, 1f, .85f, .13f, .66f, 0f, 1f, .2f); in 40..46, in 48..51 -> set(2, 2, .06f, 1.2f, .85f, .18f, if (n.program == 48) .3f else .5f, 0f, 1f, .5f)
            in 52..54 -> set(5, 5, .07f, 1.4f, .9f, .2f, .56f, 0f, 1f, .6f); 58 -> set(7, 1, .018f, .5f, .75f, .08f, .8f, .35f, .2f, 0f); 60 -> set(0, 1, .035f, .8f, .85f, .12f, .44f, .4f, .35f, .15f); in 56..63 -> set(0, 1, .016f, .5f, .8f, .1f, .56f, .95f, .4f, .3f)
            in 64..71 -> set(6, 1, .02f, .6f, .85f, .09f, .46f, .4f, .4f, .4f); in 72..79 -> set(3, 6, .024f, .9f, .9f, .1f, .66f, .25f, .3f, .55f); else -> set(3, 2, .02f, .8f, .7f, .15f, .5f, .4f, .4f, .3f)
        }
    }
    private fun bell(b: V, f: Float, l: Float, r: Float, d: Float, vararg p: Float) { b.bell = true; b.gl = l; b.gr = r; b.stage = 0; b.env = 1f; for (i in 0..3) { val q = f * p[i]; b.bi[i] = if (q < sr * .45f) q / sr else 0f; b.bp[i] = 0f; b.ba[i] = 1f / (1 + i * 1.15f); b.bd[i] = exp(-1f / (d / (1 + i * 1.1f) * sr)) } }
    private fun drum(c: FloatArray, l: Float, r: Float, s: Float, d: Int) = sample(c, l * mgDrum, r * mgDrum, s, d)
    private var mgDrum = 1f

    // A small hall: four damped combs a side and two all-passes
    private val combL = Array(4) { FloatArray((sr * floatArrayOf(.0297f, .0371f, .0411f, .0437f)[it]).toInt()) }; private val combR = Array(4) { FloatArray((sr * floatArrayOf(.0307f, .0361f, .0423f, .0449f)[it]).toInt()) }
    private val apL = Array(2) { FloatArray((sr * floatArrayOf(.005f, .0017f)[it]).toInt()) }; private val apR = Array(2) { FloatArray((sr * floatArrayOf(.0053f, .0019f)[it]).toInt()) }
    private val ci = IntArray(12); private val damp = FloatArray(8); private var hpL = 0f; private var pl1 = 0f; private var pl2 = 0f; private var pr1 = 0f; private var pr2 = 0f; private var hpR = 0f; private var xl = 0f; private var xr = 0f; private var gain = 1f
    private var ml = FloatArray(0); private var mr = FloatArray(0); private var el = FloatArray(0); private var er = FloatArray(0)

    fun render(out: FloatArray, n: Int) {
        if (ml.size < n) { ml = FloatArray(n); mr = FloatArray(n); el = FloatArray(n); er = FloatArray(n); se = FloatArray(n); al = FloatArray(n); ar = FloatArray(n) }; ml.fill(0f, 0, n); mr.fill(0f, 0, n); el.fill(0f, 0, n); er.fill(0f, 0, n)
        while (true) { val o = orders.poll() ?: break; when (o.kind) {
            0 -> { score = o.score; songFrame = (o.f * sr).toLong(); gen = o.gen; val t = o.f; next = score!!.notes.indexOfFirst { it.on >= t }.let { if (it < 0) score!!.notes.size else it }; for (v in vs) if (v.on) { v.stage = 2; v.left = 0; if (v.bell) for (i in 0..3) v.bd[i] = exp(-1f / (.05f * sr)) }; playing = true; mark(frame) }
            1 -> { val p = o.f == 0f; if (p != playing) { playing = p; mark(frame) } }
            2 -> { val g = o.f; val a = sin(o.az); val l = g * sqrt((1 - a * .75f) * .5f); val r = g * sqrt((1 + a * .75f) * .5f); val d = if (o.at >= 0 && playing) ((o.at * sr).toLong() - songFrame).coerceIn(0, sr.toLong()).toInt() else 0; sample(o.clip!!, l, r, o.pitch, d) } } }
        val s = score
        if (playing && s != null) { val end = songFrame + n; while (next < s.notes.size && (s.notes[next].on * sr).toLong() < end) { start(s.notes[next], ((s.notes[next].on * sr).toLong() - songFrame).coerceAtLeast(0).toInt()); next++ }; songFrame = end }
        for (v in vs) if (v.on) voice(v, n)
        for (x in ss) { val c = x.clip ?: continue; if (x.delay >= n) { x.delay -= n; continue }; val band = isBand(c); val L = if (band) ml else el; val R = if (band) mr else er; var i = x.delay; x.delay = 0; var pos = x.pos; val step = x.step; val gl = x.gl; val gr = x.gr; val end = c.size - 1
            while (i < n) { val k = pos.toInt(); if (k >= end) { x.clip = null; break }; val c0 = c[k]; val q = c0 + (c[k + 1] - c0) * (pos - k); L[i] += q * gl; R[i] += q * gr; pos += step; i++ }; x.pos = pos }
        val ml = ml; val mr = mr; val el = el; val er = er; val se = se; val al = al; val ar = ar; val k = 1f / (sr * .05f)
        bed(clips.water, waterLevel, wl, n, k, 3).also { wl = it }; bed(clips.night, nightLevel, nl, n, k, 2).also { nl = it }; bed(clips.wind, windLevel, gl, n, k, 2).also { gl = it }
        if (rl > .001f || railLevel > .001f) { val rr = clips.rail; val want = railLevel; val rate = railRate; var p = railPos; var g = rl; for (i in 0 until n) { g += (want - g) * k; p += rate; if (p >= rr.size) p -= rr.size; val q = rr[p.toInt()] * g; el[i] += q; er[i] += q }; railPos = p; rl = g }
        run { val mt = music * music * 1.1f * duck; val et = effects * effects * 1.2f; var m = mg; var e = eg; for (i in 0 until n) { m += (mt - m) * k; e += (et - e) * k; val dl = ml[i] * m; val dr = mr[i] * m; val fl = el[i] * e; val fr = er[i] * e; se[i] = (dl + dr) * .11f + (fl + fr) * .05f; ml[i] = dl + fl; mr[i] = dr + fr }; mg = m; eg = e }
        al.fill(0f, 0, n); ar.fill(0f, 0, n); for (j in 0..3) { comb(combL[j], j, al, n); comb(combR[j], j + 4, ar, n) }; for (j in 0..1) { pass(apL[j], 8 + j, al, n); pass(apR[j], 10 + j, ar, n) }
        // high-pass at about 90 Hz, because the speakers cannot use what lies below, then a lift for 0.8-4 kHz, the band they play best
        var hl = hpL; var hr = hpR; var l1 = pl1; var l2 = pl2; var r1 = pr1; var r2 = pr2; var g = gain
        for (i in 0 until n) { val l = ml[i] + al[i] * .5f; val r = mr[i] + ar[i] * .5f; hl += (l - hl) * .0118f; hr += (r - hr) * .0118f; l1 += (l - l1) * .098f; l2 += (l - l2) * .408f; r1 += (r - r1) * .098f; r2 += (r - r2) * .408f
            val yl = (l - hl) * .9f + (l2 - l1) * .55f; val yr = (r - hr) * .9f + (r2 - r1) * .55f; val u = if (yl < 0) -yl else yl; val w = if (yr < 0) -yr else yr; val pk = (if (u > w) u else w) * g; if (pk > .82f) g *= .82f / pk else g += (1f - g) * .00004f; out[2 * i] = yl * g; out[2 * i + 1] = yr * g }
        hpL = hl; hpR = hr; pl1 = l1; pl2 = l2; pr1 = r1; pr2 = r2; gain = g
        bed = (bed + n) % (24 * sr); frame += n
    }
    private var se = FloatArray(0); private var al = FloatArray(0); private var ar = FloatArray(0)
    private fun bed(w: FloatArray, want: Float, now: Float, n: Int, k: Float, part: Int): Float { if (now < .001f && want < .001f) return now; val size = w.size; var a = bed % size; var b = (bed + size / part) % size; var g = now; val el = el; val er = er; for (i in 0 until n) { g += (want - g) * k; el[i] += w[a] * g; er[i] += w[b] * g; if (++a == size) a = 0; if (++b == size) b = 0 }; return g }
    private fun comb(b: FloatArray, j: Int, to: FloatArray, n: Int) { var p = ci[j]; var d = damp[j]; val size = b.size; val se = se; for (i in 0 until n) { val o = b[p]; d = o * .62f + d * .38f; b[p] = se[i] + d * .79f; if (++p == size) p = 0; to[i] += o }; ci[j] = p; damp[j] = d }
    private fun pass(b: FloatArray, j: Int, x: FloatArray, n: Int) { var p = ci[j]; val size = b.size; for (i in 0 until n) { val o = b[p]; val a = x[i]; b[p] = a + o * .5f; x[i] = o - a * .5f; if (++p == size) p = 0 }; ci[j] = p }
    private val band = listOf(clips.kick, clips.snare, clips.side, clips.hat, clips.crash, clips.ride, clips.triangle, clips.jingle)
    private fun isBand(c: FloatArray): Boolean { for (b in band) if (b === c) return true; return false }
    private fun voice(v: V, n: Int) {
        var i = v.delay; if (i >= n) { v.delay -= n; return }; v.delay = 0; val ml = ml; val mr = mr; val gl = v.gl; val gr = v.gr
        if (v.bell) { val sine = sine; val age = v.age
            for (q in 0..3) { var amp = v.ba[q]; if (amp < .0004f && q > 0) continue; var ph = v.bp[q]; val inc = v.bi[q]; val dec = v.bd[q]; var g = age; for (j in i until n) { val z = ph * 1024f; val k = z.toInt(); val s0 = sine[k]; var x = amp * (s0 + (sine[k + 1] - s0) * (z - k)); if (g < 40) { x *= g / 40f; g++ }; ml[j] += x * gl; mr[j] += x * gr; ph += inc; if (ph >= 1f) ph -= 1f; amp *= dec }; v.bp[q] = ph; v.ba[q] = amp }
            v.age = age + n - i; if (v.ba[0] < .0012f) v.on = false; return }
        val a = tables.bank[v.timbre][v.oct]; val b = tables.bank[v.bright][v.oct]; val size = tables.n.toFloat(); var env = v.env; var ph = v.ph; var glow = v.glow; val gd = v.glowDecay; var tick = i; var inc = v.inc
        while (i < n) {
            if (i >= tick) { tick = i + 32; val sway = if (v.vib > 0) 1 + v.vib * .0052f * min(1f, v.age / (sr * .35f)) * sin(v.age * TAU * 5.4f / sr) else 1f; inc = v.inc * sway }; var stop = min(n, tick); val from = i
            if (v.stage < 2) { if (v.left <= 0) v.stage = 2 else stop = min(stop, i + v.left) }; val stage = v.stage; val atk = v.atk; val dec = v.dec; val sus = v.sus; val rel = v.rel
            while (i < stop) {
                if (stage == 0) { env += atk; if (env >= 1f) { env = 1f; v.stage = 1; stop = i + 1 } } else if (stage == 1) env = sus + (env - sus) * dec else env *= rel
                val p = ph * size; val k = p.toInt(); val f = p - k; val a0 = a[k]; var x = a0 + (a[k + 1] - a0) * f; if (glow > .002f) { val b0 = b[k]; x += (b0 + (b[k + 1] - b0) * f - x) * glow; glow *= gd }
                x *= env; ml[i] += x * gl; mr[i] += x * gr; ph += inc; if (ph >= 1f) ph -= 1f; i++
            }
            v.left -= i - from; v.age += i - from
        }
        v.env = env; v.ph = ph; v.glow = glow; if (v.stage == 2 && env < .0008f) v.on = false
    }
    private val sine = FloatArray(1025) { sin(TAU * it / 1024) }
    private fun wave(p: Float): Float { val q = p * 1024; val k = q.toInt(); return sine[k] + (sine[k + 1] - sine[k]) * (q - k) }
    companion object { const val DRUM = .8f }
}
