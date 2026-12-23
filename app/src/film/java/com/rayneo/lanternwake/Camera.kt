package com.rayneo.lanternwake

import org.junit.Assume.assumeTrue
import org.junit.Test
import org.lwjgl.egl.*
import org.lwjgl.opengles.*
import org.lwjgl.opengles.GLES32.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import lampblack.Pen
import java.io.*
import java.nio.ByteBuffer
import kotlin.math.*

/** Runs the app's own show, renderer and band on this computer. film.shots: "name ride at seat yaw pitch song secs[ key=val]; ..." makes stills. film.roll makes a film. */
class Camera {
    private val w = System.getProperty("film.w")?.toInt() ?: 1280; private val h = System.getProperty("film.h")?.toInt() ?: 480; private val out = File(System.getProperty("film.out") ?: ".").apply { mkdirs() }; private var ms = 0; private var fb = 0; private val pix = MemoryUtil.memAlloc(w * h * 4)
    private fun gl() { val dir = System.getProperty("film.angle"); org.lwjgl.system.Configuration.EGL_LIBRARY_NAME.set("$dir/libEGL.dylib"); org.lwjgl.system.Configuration.OPENGLES_LIBRARY_NAME.set("$dir/libGLESv2.dylib")
        MemoryStack.stackPush().use { s -> EGL.getCapabilities(); val ask = EGL.getFunctionProvider()!!.getFunctionAddress("eglGetPlatformDisplayEXT"); val d = org.lwjgl.system.JNI.callPPP(0x3202, 0L, MemoryUtil.memAddress(s.ints(0x3203, 0x3489, 0x3038)), ask); check(d != 0L); check(EGL10.eglInitialize(d, s.mallocInt(1), s.mallocInt(1))); EGL.createDisplayCapabilities(d); val c = s.mallocPointer(1); val n = s.mallocInt(1); EGL10.eglChooseConfig(d, s.ints(EGL12.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_SURFACE_TYPE, EGL10.EGL_PBUFFER_BIT, EGL10.EGL_NONE), c, n); EGL12.eglBindAPI(EGL12.EGL_OPENGL_ES_API)
            val x = EGL10.eglCreateContext(d, c[0], 0L, s.ints(0x3098, 3, EGL10.EGL_NONE)); check(x != 0L); val p = EGL10.eglCreatePbufferSurface(d, c[0], s.ints(EGL10.EGL_WIDTH, 16, EGL10.EGL_HEIGHT, 16, EGL10.EGL_NONE)); check(EGL10.eglMakeCurrent(d, p, p, x)); GLES.createCapabilities() }
        ms = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, ms); for ((f, a) in listOf(GL_RGBA8 to GL_COLOR_ATTACHMENT0, GL_DEPTH_COMPONENT24 to GL_DEPTH_ATTACHMENT)) { val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, f, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, a, GL_RENDERBUFFER, r) }; check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE)
        fb = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, fb); val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r); println("CAMERA on ${glGetString(GL_RENDERER)}") }
    private class Quill : Scribe { override fun paint(h: Hud, rgba: ByteBuffer) { Pen.begin(); for (b in h.boxes) Pen.box(b.x, b.y, b.w, b.h, b.r, b.color); for (t in h.texts) Pen.text(t.s, t.x, t.y, t.size, t.color, t.align, t.bold); for (p in Pen.end()) { rgba.put((p shr 16).toByte()); rgba.put((p shr 8).toByte()); rgba.put(p.toByte()); rgba.put((p ushr 24).toByte()) } } }
    private val dir = File("src/main/assets"); private val songs = dir.resolve("midi/lists.tsv").readLines().map { val c = it.split('\t'); Song(c[1], c[2], c[3], false, c[0]) }; private val box = ToyBox(dir.resolve("toys.bin").readBytes())
    private class Mem : Store { val m = HashMap<String, String>(); override fun get(k: String) = m[k]; override fun put(k: String, v: String) { m[k] = v } }
    private fun make(song: Int, mix: Mixer): Show { val st = Mem(); val names = songs.map { it.list }.distinct(); val pick = songs.filter { it.list == names[song / 100] }[song % 100]; st.put("song.${pick.list}", pick.file); return Show(Park(box), box, Library({ dir.resolve("midi/${it.file}").readBytes() }, songs) { emptyList() }, mix, st, true).also { it.settle() } }
    private fun grab(wide: Int = w): IntArray { glBindFramebuffer(GL_READ_FRAMEBUFFER, ms); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fb); glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST); glBindFramebuffer(GL_FRAMEBUFFER, fb); pix.clear(); glReadPixels(0, 0, wide, h, GL_RGBA, GL_UNSIGNED_BYTE, pix); val e = glGetError(); check(e == 0) { "GL error $e" }; val d = IntArray(wide * h); for (y in 0 until h) for (x in 0 until wide) { val o = ((h - 1 - y) * wide + x) * 4; d[y * wide + x] = (pix[o].toInt() and 255 shl 16) or (pix[o + 1].toInt() and 255 shl 8) or (pix[o + 2].toInt() and 255) }; glBindFramebuffer(GL_FRAMEBUFFER, ms); return d }
    private fun light(d: IntArray): String { var s = 0.0; var top = 0; for (p in d) { val l = .3 * (p shr 16 and 255) + .59 * (p shr 8 and 255) + .11 * (p and 255); s += l; if (l > 217) top++ }; return "average light %.1f%%, near white %.2f%%".format(s / d.size / 2.55, 100.0 * top / d.size) }

    @Test fun stills() {
        val list = System.getProperty("film.shots"); assumeTrue(list != null); gl(); val pics = ArrayList<Pair<String, IntArray>>(); val eye = System.getProperty("film.both") == null
        val stage = Stage(box, Quill())
        for (line in list!!.split(';').map { it.trim() }.filter { it.isNotEmpty() }) { val f = line.split(Regex("\\s+")); val mix = Mixer(48000); val s = make(f[6].toInt(), mix); glBindFramebuffer(GL_FRAMEBUFFER, ms); stage.create(s.park.rides); stage.size(w, h); val i = Intent(); val hp = HeadPose(); hp.fake(f[4].toFloat(), f[5].toFloat()); i.basis = hp.rel; for (kv in f.drop(8)) { val (k, v) = kv.split('='); if (k != "menu" && k != "run") s.set(k, v.toInt()) }
            val secs = f[7].toFloat(); val b = FloatArray(1600 * 2); var t = 0f; var fr = 0.0; val lead = f.firstOrNull { it.startsWith("run=") }?.substringAfter('=')?.toFloat() ?: 1.2f; s.jump(f[1].toInt(), f[2].toFloat() - lead, f[3].toInt()); s.settle(); while (t < secs - lead) { mix.render(b, 1600); fr += 1600; t += 1 / 30f }; while (t < secs) { mix.render(b, 1600); fr += 1600; t += 1 / 30f; s.frame(1 / 30f, i, fr) }
            if (f.any { it.startsWith("menu") }) { i.back = true; s.frame(1 / 30f, i, fr); i.back = false; repeat(f.first { it.startsWith("menu") }.substringAfter('=').toInt()) { i.stepX = 1; s.frame(1 / 30f, i, fr); i.stepX = 0 }; repeat(30) { s.frame(1 / 30f, i, fr) } }
            glBindFramebuffer(GL_FRAMEBUFFER, ms); val n0 = System.nanoTime(); stage.draw(s); val im = grab(if (eye) w / 2 else w); println("STILL ${f[0]} s=${s.s} ${stage.triangles / 1000}k triangles, ${stage.copies} parts, " + light(im)); pics.add(f[0] to im) }
        Pen.sheet(pics.map { it.second }.toTypedArray(), pics.map { it.first }.toTypedArray(), if (eye) w / 2 else w, h, System.getProperty("film.cols")?.toInt() ?: 3, File(out, (System.getProperty("film.name") ?: "sheet") + ".png").path)
    }
    /** film.roll: "ride from seat yaw pitch song secs[ key=val]; ..." -> raw RGB on a pipe to ffmpeg, plus the band's own sound. */
    @Test fun roll() {
        val list = System.getProperty("film.roll"); assumeTrue(list != null); gl(); val fps = 30; val name = System.getProperty("film.name") ?: "film"; val wav = File(out, "$name.pcm").outputStream().buffered(); val mono = System.getProperty("film.both") == null; val vw = if (mono) w / 2 else w
        val ff = ProcessBuilder("/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", "${vw}x$h", "-r", "$fps", "-i", "-", "-c:v", "libx264", "-crf", "17", "-preset", "veryfast", "-pix_fmt", "yuv420p", File(out, "$name-silent.mp4").path).redirectErrorStream(true).redirectOutput(File(out, "$name.log")).start(); val pipe = ff.outputStream.buffered(1 shl 20); val stage = Stage(box, Quill()); val row = ByteArray(vw * h * 3); val mix = Mixer(48000)
        for (line in list!!.split(';').map { it.trim() }.filter { it.isNotEmpty() }) { val f = line.split(Regex("\\s+")); val s = make(f[5].toInt(), mix); glBindFramebuffer(GL_FRAMEBUFFER, ms); stage.create(s.park.rides); stage.size(w, h); val i = Intent(); val hp = HeadPose(); hp.fake(f[3].toFloat(), f[4].toFloat()); i.basis = hp.rel; var turn = 0f; for (kv in f.drop(7)) { val (k, v) = kv.split('='); if (k == "turn") turn = v.toFloat() else if (k == "hop") Unit else s.set(k, v.toInt()) }; s.jump(f[0].toInt(), f[1].toFloat(), f[2].toInt()); s.settle(); val hop = f.firstOrNull { it.startsWith("hop=") }?.substringAfter('=')?.toFloat() ?: 0f; val n = 48000 / fps; val b = FloatArray(n * 2); val total = (f[6].toFloat() * fps).toInt()
            repeat(total) { k -> mix.render(b, n); val fade = min(1f, min(k / 8f, (total - k) / 10f)); for (x in b) { val v = (x * fade * 32000).toInt(); wav.write(v); wav.write(v shr 8) }; if (turn != 0f) { hp.fake(f[3].toFloat() + turn * smooth(k / total.toFloat()), f[4].toFloat()); i.basis = hp.rel }; i.stepX = if (hop > 0 && k > 0 && k % (hop * fps).toInt() == 0) 1 else 0; s.frame(1f / fps, i, mix.frame.toDouble()); s.view.fade *= fade; glBindFramebuffer(GL_FRAMEBUFFER, ms); stage.draw(s); val d = grab(vw); var o = 0; for (y in 0 until h) for (x in 0 until vw) { val p = d[y * vw + x]; row[o++] = p.toByte(); row[o++] = (p shr 8).toByte(); row[o++] = (p shr 16).toByte() }; pipe.write(row) } }
        pipe.close(); wav.close(); ff.waitFor(); println("ROLL done")
    }
}
