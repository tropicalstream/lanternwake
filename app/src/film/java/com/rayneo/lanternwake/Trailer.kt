package com.rayneo.lanternwake

import lampblack.Pen
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.lwjgl.egl.*
import org.lwjgl.opengles.*
import org.lwjgl.opengles.GLES32.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.*

/** Films trailer/shots.txt. One song runs under every ride, so a cut never breaks step. tools/trailer.sh runs several of these side by side. */
class Trailer {
    private val vw = System.getProperty("film.w")?.toInt() ?: 1920; private val w = vw * 2; private val h = System.getProperty("film.h")?.toInt() ?: 1080; private val out = File(System.getProperty("film.out") ?: ".").apply { mkdirs() }; private var ms = 0; private var fb = 0; private val pix = MemoryUtil.memAlloc(w * h * 4); private val root = File(System.getProperty("film.root") ?: "..")
    private fun gl() { val dir = System.getProperty("film.angle"); org.lwjgl.system.Configuration.EGL_LIBRARY_NAME.set("$dir/libEGL.dylib"); org.lwjgl.system.Configuration.OPENGLES_LIBRARY_NAME.set("$dir/libGLESv2.dylib")
        MemoryStack.stackPush().use { s -> EGL.getCapabilities(); val ask = EGL.getFunctionProvider()!!.getFunctionAddress("eglGetPlatformDisplayEXT"); val d = org.lwjgl.system.JNI.callPPP(0x3202, 0L, MemoryUtil.memAddress(s.ints(0x3203, 0x3489, 0x3038)), ask); check(d != 0L); check(EGL10.eglInitialize(d, s.mallocInt(1), s.mallocInt(1))); EGL.createDisplayCapabilities(d); val c = s.mallocPointer(1); val n = s.mallocInt(1); EGL10.eglChooseConfig(d, s.ints(EGL12.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_SURFACE_TYPE, EGL10.EGL_PBUFFER_BIT, EGL10.EGL_NONE), c, n); EGL12.eglBindAPI(EGL12.EGL_OPENGL_ES_API)
            val x = EGL10.eglCreateContext(d, c[0], 0L, s.ints(0x3098, 3, EGL10.EGL_NONE)); check(x != 0L); val p = EGL10.eglCreatePbufferSurface(d, c[0], s.ints(EGL10.EGL_WIDTH, 16, EGL10.EGL_HEIGHT, 16, EGL10.EGL_NONE)); check(EGL10.eglMakeCurrent(d, p, p, x)); GLES.createCapabilities() }
        ms = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, ms); for ((f, a) in listOf(GL_RGBA8 to GL_COLOR_ATTACHMENT0, GL_DEPTH_COMPONENT24 to GL_DEPTH_ATTACHMENT)) { val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, f, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, a, GL_RENDERBUFFER, r) }; check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE)
        fb = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, fb); val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r); println("CAMERA on ${glGetString(GL_RENDERER)}") }
    private fun grab(wide: Int = w): IntArray { glBindFramebuffer(GL_READ_FRAMEBUFFER, ms); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fb); glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST); glBindFramebuffer(GL_FRAMEBUFFER, fb); pix.clear(); glReadPixels(0, 0, wide, h, GL_RGBA, GL_UNSIGNED_BYTE, pix); val e = glGetError(); check(e == 0) { "GL error $e" }; val d = IntArray(wide * h); for (y in 0 until h) for (x in 0 until wide) { val o = ((h - 1 - y) * wide + x) * 4; d[y * wide + x] = (pix[o].toInt() and 255 shl 16) or (pix[o + 1].toInt() and 255 shl 8) or (pix[o + 2].toInt() and 255) }; glBindFramebuffer(GL_FRAMEBUFFER, ms); return d }
    private class Blank : Scribe { override fun paint(h: Hud, rgba: ByteBuffer) { while (rgba.hasRemaining()) rgba.put(0) } }
    private class Mem : Store { val m = HashMap<String, String>(); override fun get(k: String) = m[k]; override fun put(k: String, v: String) { m[k] = v } }
    private class Move(val a: FloatArray, val b: FloatArray) { fun at(i: Int, u: Float) = lerp(a[min(i, a.size - 1)], b[min(i, b.size - 1)], u) }
    private fun move(s: String): Move { val p = s.trim().split('>').map { q -> q.trim().split(',').map { it.trim().toFloat() }.toFloatArray() }; return Move(p[0], p.last()) }
    private class Shot(val name: String, val bar: Float, val len: Float, val ride: Int, val s: Float, val eye: Move, val yaw: Move, val pitch: Move, val opt: Map<String, String>)
    private val bar = 4 * 60f / 136
    private fun list() = File(root, "trailer/shots.txt").readLines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.map { l -> val f = l.split('|').map { it.trim() }; val n = f[1].split(Regex("\\s+")).map { it.toFloat() }; val r = f[2].split(Regex("\\s+")); Shot(f[0], n[0], n[1], r[0].toInt(), r[1].toFloat(), move(f[3]), move(f[4]), move(f[5]), f.getOrElse(6) { "" }.split(' ').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }) }

    @Test fun film() {
        val part = System.getProperty("film.part"); assumeTrue(part != null); val (me, of) = part!!.split('/').map { it.toInt() }; val still = System.getProperty("film.mode") == "still"; val fps = System.getProperty("film.fps")?.toInt() ?: 60; val only = System.getProperty("film.only")?.split(',')?.toSet()
        gl(); val assets = File(root, "app/src/main/assets"); val box = ToyBox(assets.resolve("toys.bin").readBytes()); val bytes = File(root, "trailer/trailer.mid").readBytes(); val mix = Mixer(48000); val park = Park(box); val songs = park.rides.map { it.list }.distinct().map { Song("trailer-$it.mid", "", "", false, it) }
        val show = Show(park, box, Library({ bytes }, songs) { emptyList() }, mix, Mem(), true); show.settle(); val stage = Stage(box, Blank(), 1280, 720); glBindFramebuffer(GL_FRAMEBUFFER, ms); stage.create(park.rides); stage.size(w, h)
        list().forEachIndexed { k, q ->
            if (only != null) { if (q.name !in only) return@forEachIndexed } else if (k % of != me) return@forEachIndexed
            show.view.aspect = vw / h.toFloat(); val f0 = (q.bar * bar * fps).roundToInt(); val total = ((q.bar + q.len) * bar * fps).roundToInt() - f0; val n = 48000 / fps; val b = FloatArray(n * 2); val i = Intent(); val hp = HeadPose(); val pre = fps * 7 / 10; val o = q.opt
            for ((key, v) in mapOf("colour" to "2", "light" to "3", "glow" to "1", "pace" to "1", "view" to "0", "words" to "0", "scares" to "0") + o.filterKeys { it in setOf("colour", "light", "pace", "view") }) show.set(key, v.toInt())
            show.free = null; show.jump(q.ride, q.s - .7f * Show.PACE[(o["pace"] ?: "1").toInt()], (o["seat"] ?: "1").toInt()); show.settle(); show.cue((f0 - pre) / fps.toFloat()); o["scare"]?.split('@')?.let { show.spook(it[0].toInt(), it[1].toFloat() * bar + pre / fps.toFloat()) }
            val file = File(out, q.name); val picks = if (still) setOf(total / 12, total / 2, total * 11 / 12) else emptySet(); val sound = if (still) null else File("$file.pcm").outputStream().buffered(); val hop = o["hop"]?.toFloat(); val hues = o["hues"]; val zoom = o["zoom"]?.let { move(it) }; val end = if (o["end"] == "1") Closing(box, park) else null; val pics = ArrayList<IntArray>()
            val ff = if (still) null else ProcessBuilder("/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", "${vw}x$h", "-r", "$fps", "-i", "-", "-c:v", "libx264", "-crf", "14", "-preset", "veryfast", "-pix_fmt", "yuv420p", "$file.mp4").redirectErrorStream(true).redirectOutput(File("$file.log")).start(); val pipe = ff?.outputStream?.buffered(1 shl 20); val row = ByteArray(vw * h * 3)
            for (k2 in -pre until total) {
                val u = (k2 / max(1f, total - 1f)).coerceIn(0f, 1f); val e = smooth(u); if (o["seat"] == null) show.free = Seat("", q.eye.at(0, e), q.eye.at(1, e), q.eye.at(2, e)); hp.fake(q.yaw.at(0, e), q.pitch.at(0, e)); i.basis = hp.rel
                i.stepX = if (hop != null && k2 > 0 && floor(k2 * 4 / (fps * bar * hop)) != floor((k2 - 1) * 4 / (fps * bar * hop))) 1 else 0; if (hues != null && k2 >= 0) show.set("colour", hues[min(hues.length - 1, (u * hues.length).toInt())] - '0')
                mix.music = 0f; mix.render(b, n); show.frame(1f / fps, i, mix.frame.toDouble()); show.hud.alpha = 0f; show.view.sep = 0f; if (k2 < 0) continue; zoom?.let { show.view.tanY *= it.at(0, e) }
                val t = (f0 + k2) / fps.toFloat() - q.bar * bar; end?.draw(show, t, bar); if (q.bar == 0f) show.view.fade *= smooth(k2 / fps / 1.6f); if (sound != null) { val edge = min(1f, min(k2 / (fps * .05f), (total - k2) / (fps * .12f))); for (x in b) { val v = (x * edge * 32000).toInt(); sound.write(v); sound.write(v shr 8) } }
                if (still && k2 !in picks) continue; glBindFramebuffer(GL_FRAMEBUFFER, ms); stage.draw(show); val d = grab(vw); end?.type(d, vw, h, t, bar)
                if (still) pics += d else { var z = 0; for (p in d) { row[z++] = p.toByte(); row[z++] = (p shr 8).toByte(); row[z++] = (p shr 16).toByte() }; pipe!!.write(row) }
            }
            if (still) Pen.sheet(pics.toTypedArray(), arrayOf("${q.name}  bar ${q.bar}", ".", "."), vw, h, 3, "$file.png") else { pipe!!.close(); sound!!.close(); ff!!.waitFor() }; println("SHOT $k ${q.name} $total frames")
        }
    }
    /** The score by itself, in one unbroken pass, with a brush of curtain at each change of ride. */
    @Test fun band() { assumeTrue(System.getProperty("film.band") != null); val mix = Mixer(48000); mix.music = .86f; mix.effects = .8f; val sc = Midi.read(File(root, "trailer/trailer.mid").readBytes(), "trailer"); val f = File(out, "_score.pcm").outputStream().buffered(); val b = FloatArray(960); mix.play(sc, 0f, 1); val total = (54.4f * bar * 100).toInt(); val cuts = (8..44 step 4).map { it * bar - .42f }
        for (k in 0 until total) { val t = k / 100f; if (cuts.any { t <= it && it < t + .01f }) mix.fx(Fx.SWISH, .5f); mix.render(b, 480); val e = smooth((total - k) / 90f); for (x in b) { val v = (x * e * 32000).toInt(); f.write(v); f.write(v shr 8) } }; f.close(); println("BAND ${total / 100f} s") }
}

/** The last picture. Fireflies gather over the harbour and settle into the name, one toy from each ride takes a bow, and the water keeps a copy. */
private class Closing(private val box: ToyBox, private val park: Park) {
    private val spots = Pen.dots("Lanternwake", "Arial Rounded MT Bold", .062f); private val n = spots.size / 2; private val wide = spots.filterIndexed { i, _ -> i % 2 == 0 }.max(); private val size = 1.2f; private val mid = 2.72f; private val far = -8.6f
    private fun T(k: String) = box[k]
    fun draw(show: Show, t: Float, bar: Float) {
        val b = show.bench; val v = show.view; val tr = park.rides[1].track; val s = show.s; val a = tr.yaw(s); val px = tr.x(s); val pz = tr.z(s); val pool = tr.y(s); val beat = bar / 4; val c = cos(a); val sn = sin(a)
        v.right[0] = c; v.right[1] = 0f; v.right[2] = -sn; v.up[0] = 0f; v.up[1] = 1f; v.up[2] = 0f; v.back[0] = sn; v.back[1] = 0f; v.back[2] = c; v.eye[0] = px; v.eye[1] = pool + 1.36f; v.eye[2] = pz; v.tanY = .30f; v.fade = 1f; v.pool = pool; v.lamp[0] = px - sn * 2; v.lamp[1] = pool + 2.6f; v.lamp[2] = pz - c * 2; v.boat[4] = 0f
        b.begin(v.eye, v.right, v.up, floatArrayOf(-sn, 0f, -c), v.tanY * sqrt(1 + v.aspect * v.aspect) * 1.1f); val clock = b.clock; val m = b.m; val whole = 2 * bar; val bow = 4 * bar; val pop = if (t > whole) exp(-(t - whole) * 3.2f) else 0f; val ta = if (t > bow) exp(-(t - bow) * 2.6f) else 0f
        fun home() { m.reset(); m.move(px, pool, pz); m.ry(a) }
        for (i in 0 until n) {
            val x = spots[2 * i]; val y = spots[2 * i + 1]; val h1 = hash(i, 1); val h2 = hash(i, 2); val h3 = hash(i, 3); val along = (x + wide) / (2 * wide); val leave = .25f + 1.05f * bar * along + .35f * h1; val u = smooth((t - leave) / (whole - .16f - leave).coerceIn(.35f, 1.5f)); val wx = (h1 - .5f) * 15f + .8f * sin(clock * .9f + i); val wy = .35f + 4.2f * h2 + .3f * sin(clock * 1.1f + i * 2); val wz = far + 3.4f * (h3 - .35f)
            val wave = (if (t > whole) .11f * exp(-((t - whole - (x + wide) * .26f) / .13f).pow(2)) else 0f) + .09f * ta * abs(sin((t - bow) * 11f)); val swirl = (1 - u) * u * 2.2f; val tx = lerp(wx, x * size, u) + swirl * sin(u * 7f + i); val ty = lerp(wy, mid + y * size + wave, u) + swirl * .5f * cos(u * 7f + i); val tz = lerp(wz, far, u); home(); val col = PASTEL[(along * 7.99f + (if (t > whole) (t - whole) / beat * .5f else 0f)).toInt() % 8]
            val lit = if (u < 1f) .55f + .45f * sin(clock * 3f + i).pow(2) else .8f + .35f * pop + .25f * ta + .12f * sin(clock * 5f + i * 1.7f); if (u > .55f) b.at(tx, ty, tz, 0f, .6f * smooth((u - .55f) / .45f)) { b.toy(T("bulb"), if (u > .9f) col else WARM, -.35f + .3f * lit) }; b.halo(tx, ty, tz + .05f, .10f + .05f * (1 - u) + .05f * pop, if (u > .8f) col else 0xF0EC90, .55f * lit); if (u < .9f) b.halo(tx, ty, tz, .035f, 0xFFFFD8, 1f - u)
        }
        for (k in 0..8) {
            val up = whole + 2 * beat + k * beat * .5f; val rise = smooth((t - up + .12f) / .3f); if (rise <= 0f) continue; val over = 1f + .16f * exp(-max(0f, t - up) * 5f) * sin((t - up) * 20f); val hop = .13f * abs(sin((t / beat + k * .5f) * PI.toFloat())) * (if (t < bow) 1f else .35f) + .32f * ta * abs(sin((t - bow) * 7f)); val arms = if (t > bow) 1f else .35f + .4f * abs(sin((t / beat) * PI.toFloat() + k))
            home(); m.move((k - 4) * .82f, -1.2f * (1 - rise), far + .9f + .07f * abs(k - 4)); b.at(0f, 0f, 0f) { m.size(.8f, .7f, .8f); b.toy(T("lilypad"), 0xB8E0C0) }; b.halo(0f, .5f, .2f, .8f, PASTEL[k % 8], .12f + .2f * pop + .25f * ta); m.move(0f, .05f + hop, 0f); m.rz(.09f * sin((t / beat + k) * PI.toFloat())); m.ry(-.07f * (k - 4)); m.size(.92f, .92f * over, .92f); cast(b, k, arms, t)
        }
        home(); for (i in 0 until 60) b.halo((hash(i, 5) - .5f) * 17f + .6f * sin(clock * .5f + i), .2f + 4.6f * hash(i, 6) + .3f * sin(clock * .7f + i * 3), far + 2.5f * (hash(i, 7) - .6f), .10f, 0xF0EC90, .5f * sin(clock * (.7f + hash(i, 8)) + i).pow(2))
        if (t > bow) { val u = t - bow; for (i in 0 until 90) { val an = hash(i, 9) * TAU; val r = (1.5f + 6.5f * hash(i, 10)) * (1 - exp(-u * 2.3f)); val x = r * cos(an) * 1.15f; val y = mid + r * sin(an) * .55f - .55f * u * u; if (y > .03f) { b.at(x, y, far - .4f + 1.6f * hash(i, 11), u * 4 + i, .07f) { m.rx(u * 6 + i); b.toy(T("star"), PASTEL[i % 8], .35f, (1 - u / 2.6f).coerceIn(0f, 1f)) }; b.halo(x, y, far, .12f, PASTEL[i % 8], .5f * (1 - u / 2.2f).coerceAtLeast(0f)) } } }
        m.reset(); for (i in 0 until park.sky.size / 5) { val o = i * 5; b.haloAt(b.ex + park.sky[o] * 60, b.ey + park.sky[o + 1] * 60, b.ez + park.sky[o + 2] * 60, .34f * park.sky[o + 3], PASTEL[park.sky[o + 4].toInt()], .6f, 90f) }
        for (i in 0..5) { val x = (i - 2.5f) * 1.75f; val g = .22f * smooth((t - .8f - i * .25f) / .8f) + .2f * pop; val q = PASTEL[(i * 3) % 8]; val z = i * 7; v.lights[z] = px + c * x + sn * far; v.lights[z + 1] = pool + mid; v.lights[z + 2] = pz - sn * x + c * far; v.lights[z + 3] = (q shr 16 and 255) / 255f * g; v.lights[z + 4] = (q shr 8 and 255) / 255f * g; v.lights[z + 5] = (q and 255) / 255f * g }
    }
    private fun cast(b: Bench, k: Int, arms: Float, t: Float) { with(park) { val m = b.m; when (k) {
        0 -> { m.size(1.05f, 1.05f, 1.05f); b.acorn(PASTEL[1], arms, arms, 0f, 0f, t * 3) }
        1 -> b.otter(PASTEL[4], -.4f - 2f * arms, -.4f - 2f * arms, -.1f, 0f)
        2 -> { b.toy(T("owl.body")); b.part(T("owl.wingR"), rz = 1.9f * arms); b.part(T("owl.wingL"), rz = -1.9f * arms); b.toy(T("owl.head")) }
        3 -> b.ghost(0xE0ECE8, arms, arms, 0f, 0f, PASTEL[7], .05f)
        4 -> { m.size(1.45f, 1.45f, 1.45f); b.toy(T("bit.body"), 0x70F0F0, .15f); b.at(-.11f, 0f, 0f) { b.toy(T("bit.foot")) }; b.at(.11f, 0f, 0f) { b.toy(T("bit.foot")) }; b.at(0f, .22f, .2f) { m.size(1f, .6f + 2.4f * arms, 1f); b.toy(T("bit.mouth")) } }
        5 -> { m.size(.82f, .82f, .82f); b.toy(T("snow.body")); b.part(T("snow.armR"), 0f, 0f, .9f * arms); b.part(T("snow.armL"), 0f, 0f, -.9f * arms); b.toy(T("snow.head")); b.at(0f, .875f, .165f) { m.size(1f, .3f + arms, 1f); b.toy(T("snow.mouth")) } }
        6 -> { b.toy(T("panda.body")); b.part(T("panda.armR"), -.2f - .35f * arms, 0f, .45f + .75f * arms); b.part(T("panda.armL"), -.2f - .35f * arms, 0f, -.45f - .75f * arms); b.toy(T("panda.head")) }
        7 -> { m.size(1.08f, 1.08f, 1.08f); b.toy(T("dillo.body")); b.part(T("dillo.armR"), -.3f - 1.8f * arms); b.part(T("dillo.armL"), -.3f - 1.8f * arms); b.toy(T("dillo.head")) }
        else -> { m.size(.8f, .8f, .8f); b.toy(T("troll.body")); b.part(T("troll.armR"), -.4f - 1.7f * arms); b.part(T("troll.armL"), -.4f - 1.7f * arms); b.toy(T("troll.head")) } } } }
    fun type(d: IntArray, w: Int, h: Int, t: Float, bar: Float) { Pen.line(d, w, h, "github.com/tropicalstream/lanternwake", "Arial Rounded MT Bold", h * .0405f, w / 2f, h * .945f, smooth((t - 2.25f * bar) / .5f), 0xF4E4C0); val f = 1 - smooth((t - 5.9f * bar) / (.45f * bar)); if (f < 1f) for (i in d.indices) { val p = d[i]; d[i] = ((p shr 16 and 255) * f).toInt() shl 16 or (((p shr 8 and 255) * f).toInt() shl 8) or ((p and 255) * f).toInt() } }
}
