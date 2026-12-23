package com.rayneo.lanternwake

import android.app.Activity
import android.app.Application
import android.graphics.*
import android.media.AudioManager
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.view.*
import com.ffalcon.mercury.android.sdk.MercurySDK
import java.io.File
import java.nio.ByteBuffer
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10

class LanternApp : Application() { override fun onCreate() { super.onCreate(); MercurySDK.init(this) } }

private class Ink : Scribe {
    private val bmp = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888); private val c = Canvas(bmp); private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val reg = Typeface.create("sans-serif", Typeface.NORMAL); private val bold = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    override fun paint(h: Hud, rgba: ByteBuffer) { bmp.eraseColor(0); p.clearShadowLayer(); for (b in h.boxes) { p.color = b.color; c.drawRoundRect(b.x, b.y, b.x + b.w, b.y + b.h, b.r, b.r, p) }; for (t in h.texts) { p.typeface = if (t.bold) bold else reg; p.textSize = t.size; p.color = t.color; p.textAlign = when (t.align) { 0 -> Paint.Align.LEFT; 1 -> Paint.Align.CENTER; else -> Paint.Align.RIGHT }; c.drawText(t.s, t.x, t.y, p) }; bmp.copyPixelsToBuffer(rgba) }
}

/** The glasses are one 1280 x 480 screen: left eye, then right eye. */
class MainActivity : Activity(), GLSurfaceView.Renderer {
    private lateinit var view: GLSurfaceView; private lateinit var show: Show; private lateinit var stage: Stage; private lateinit var speaker: Speaker; private lateinit var head: Head; private lateinit var mix: Mixer; private val temple = Temple(); private val now = Intent()
    private var last = 0L; private var frames = 0; private var since = 0L; private var busy = 0L; private var worst = 0L; @Volatile private var order: android.content.Intent? = null
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); volumeControlStream = AudioManager.STREAM_MUSIC
head = Head(this); order = intent
        Thread({ val t = System.nanoTime(); build(); ready = true; Log.i("Lanternwake", "Ready after ${(System.nanoTime() - t) / 1000000} ms"); runOnUiThread { if (front) speaker.start() } }, "setup").start()
        view = GLSurfaceView(this).apply { setEGLContextClientVersion(3); setEGLConfigChooser(Smooth()); preserveEGLContextOnPause = true; setRenderer(this@MainActivity); isSoundEffectsEnabled = false }; setContentView(view)
    }
    /** The toys, the band and the songs take a moment, so the glasses show a small lantern meanwhile. */
    @Volatile private var ready = false; private var made = false; private var front = false; private var wide = 1280; private var high = 480
    private fun build() {
        val rate = getSystemService(AudioManager::class.java).getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()?.takeIf { it in 32000..48000 } ?: 48000
        val box = ToyBox(assets.open("toys.bin").use { it.readBytes() }); mix = Mixer(rate); speaker = Speaker(this, mix); val prefs = getSharedPreferences("park", MODE_PRIVATE); val folder = getExternalFilesDir("midi")?.also { it.mkdirs() }
        val songs = assets.open("midi/lists.tsv").bufferedReader().readLines().filter { it.isNotBlank() }.map { val c = it.split('\t'); Song(c[1], c[2], c[3], false, c[0]) }; val lists = songs.map { it.list }.distinct()
        // The rider's own files: midi/ for the anthem rides, or midi/<list>/ for any other. The haunted list also answers to its first name
        fun own(list: String, sub: String) = folder?.let { if (sub.isEmpty()) it else File(it, sub) }?.also { it.mkdirs() }?.listFiles { f -> f.isFile && f.length() in 1..4_000_000 && f.extension.lowercase() in setOf("mid", "midi") }?.sortedBy { it.name.lowercase() }?.take(300)?.map { Song(if (sub.isEmpty()) it.name else "$sub/${it.name}", it.nameWithoutExtension, "Your own MIDI file", true, list) } ?: emptyList()
        val lib = Library({ s -> if (s.own) File(folder, s.file).readBytes() else assets.open("midi/${s.file}").use { it.readBytes() } }, songs) { lists.flatMap { own(it, if (it == "anthems") "" else it) } + own("haunt", "haunted") }
        show = Show(Park(box), box, lib, mix, object : Store { override fun get(k: String) = prefs.getString(k, null); override fun put(k: String, v: String) = prefs.edit().putString(k, v).apply() }, head.available); show.recentre = head::recentre; show.quit = { runOnUiThread { finish() } }; stage = Stage(box, Ink())
    }
    /** Four samples a pixel if the glasses offer them, otherwise none. */
    private class Smooth : GLSurfaceView.EGLConfigChooser { override fun chooseConfig(e: EGL10, d: EGLDisplay): EGLConfig { for (s in intArrayOf(4, 2, 0)) { val want = intArrayOf(EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 24, 0x3040, 0x40, EGL10.EGL_SAMPLE_BUFFERS, if (s > 0) 1 else 0, EGL10.EGL_SAMPLES, s, EGL10.EGL_NONE); val c = arrayOfNulls<EGLConfig>(1); val n = IntArray(1); if (e.eglChooseConfig(d, want, c, 1, n) && n[0] > 0) return c[0]!! }; error("No usable display mode") } }
    override fun onNewIntent(i: android.content.Intent) { super.onNewIntent(i); order = i }
    override fun onResume() { super.onResume(); front = true; if (ready) speaker.start(); head.start(); last = 0L; view.onResume() }
    override fun onPause() { view.onPause(); front = false; head.stop(); if (ready) speaker.stop(); super.onPause() }
    @Suppress("DEPRECATION") override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION }
    override fun dispatchTouchEvent(e: MotionEvent) = temple.touch(e)
    override fun dispatchGenericMotionEvent(e: MotionEvent) = if (e.actionMasked in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP)) temple.touch(e) else super.dispatchGenericMotionEvent(e)
    override fun dispatchKeyEvent(e: KeyEvent) = temple.key(e) || super.dispatchKeyEvent(e)
    override fun onSurfaceCreated(gl: GL10?, c: EGLConfig?) { made = false }
    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) { wide = w; high = h; if (made) stage.size(w, h) }
    override fun onDrawFrame(gl: GL10?) {
        if (!ready) { waiting(); return }; if (!made) { stage.create(show.park.rides); stage.size(wide, high); made = true; last = 0L }
        val t = System.nanoTime(); val dt = if (last == 0L) .016f else ((t - last) / 1e9f).coerceIn(.001f, .05f); if (last != 0L) worst = maxOf(worst, t - last); last = t; order?.let { order = null; orders(it) }
        temple.drain(now); head.drain(now); show.frame(dt, now, speaker.heard(t + 28_000_000L)); stage.draw(show); busy += System.nanoTime() - t; frames++
        if (t - since > 3_000_000_000L) { if (since > 0) Log.i("Lanternwake", "%.1f fps, worst %.0f ms, cpu %.1f ms, %dk triangles, %d parts, song %.2f s, band %.0f%%, gaps %d".format(frames / ((t - since) / 1e9), worst / 1e6, busy / 1e6 / frames, stage.triangles / 1000, stage.copies, show.songT, speaker.load * 100, speaker.gaps)); since = t; frames = 0; busy = 0; worst = 0 }
    }
    /** A warm light that breathes in both eyes until the park opens. */
    private fun waiting() { val g = (.42f + .2f * kotlin.math.sin(System.nanoTime() / 4.5e8).toFloat()); GLES30.glDisable(GLES30.GL_SCISSOR_TEST); GLES30.glClearColor(0f, 0f, 0f, 1f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT); GLES30.glEnable(GLES30.GL_SCISSOR_TEST); for (e in 0..1) for ((w, h, k) in SHAPE) { GLES30.glScissor(wide / 4 + e * wide / 2 - w / 2, high / 2 + h.first, w, h.second); GLES30.glClearColor(.95f * g * k, .66f * g * k, .34f * g * k, 1f); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT) }; GLES30.glDisable(GLES30.GL_SCISSOR_TEST) }
    private companion object { val SHAPE = listOf(Triple(22, -16 to 30, 1f), Triple(30, 14 to 5, .6f), Triple(12, 19 to 6, .6f), Triple(26, -20 to 4, .6f)) }
    /** For checking a scene, and harmless to anyone else: --ei ride 1 --ef at 70 --ei seat 5 --es head 0.6,0 */
    private fun orders(i: android.content.Intent) { if (i.hasExtra("at") || i.hasExtra("ride")) show.jump(i.getIntExtra("ride", 0).coerceIn(0, show.park.rides.size - 1), i.getFloatExtra("at", 0f), i.getIntExtra("seat", show.seat).coerceIn(0, SEATS.size - 1)); i.getStringExtra("head")?.let { h -> head.fake = if (h == "off") null else h.split(',').map { it.toFloat() }.toFloatArray() } }
}
