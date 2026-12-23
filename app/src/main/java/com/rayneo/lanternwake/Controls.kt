package com.rayneo.lanternwake

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.*

/** One frame of intent. Filled on the GL thread. */
class Intent { var stepX = 0; var stepY = 0; var tap = false; var back = false; var centre = false; var basis = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f) }

/** Right temple only: slide, tap, double tap. The left pad belongs to the system's volume.
 *  One firm click can arrive as a touch and a key together, so the two are merged. */
class Temple(private val now: () -> Long = { SystemClock.uptimeMillis() }) {
    private var x0 = 0f; private var y0 = 0f; private var lx = 0f; private var ly = 0f; private var t0 = 0L; private var moved = false; private var axis = 0; private var ax = 0f; private var ay = 0f; private var given = 0
    private var stepX = 0; private var stepY = 0; private var lastTap = 0L; private var lastSource = 0; private var streak = 0; private var back = false
    private fun left(n: String?) = n?.contains("cyttsp6", true) == true
    fun touch(e: MotionEvent): Boolean { if (!left(e.device?.name)) finger(e.actionMasked, e.x, e.y, e.eventTime); return true }
    @Synchronized fun finger(action: Int, x: Float, y: Float, t: Long) {
        when (action) {
            MotionEvent.ACTION_DOWN -> { x0 = x; y0 = y; lx = x; ly = y; t0 = t; moved = false; axis = 0; ax = 0f; ay = 0f; given = 0 }
            MotionEvent.ACTION_MOVE -> { if (!moved && max(abs(x - x0), abs(y - y0) * 1.6f) > 34f) { moved = true; axis = if (abs(x - x0) >= abs(y - y0) * 1.6f) 1 else 2; lx = x0; ly = y0 }
                if (moved) { if (axis == 1) ax += (x - lx) / 900f else ay -= (y - ly) / 380f; lx = x; ly = y; val need = if (given == 0) .09f else .24f; if (abs(ax) > need) { stepX += sign(ax).toInt(); ax = 0f; given++ }; if (abs(ay) > need) { stepY += sign(ay).toInt(); ay = 0f; given++ } } }
            MotionEvent.ACTION_UP -> if (!moved && t - t0 < 420) tapped(1, t) else if (moved && given == 0) { if (axis == 1) stepX += sign(x - x0).toInt() else stepY -= sign(y - y0).toInt() }
        }
    }
    fun key(e: KeyEvent): Boolean {
        if (left(e.device?.name)) return e.keyCode !in setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE)
        val hit = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
        when (e.keyCode) {
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (hit) tapped(2, e.eventTime)
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> synchronized(this) { if (hit && e.eventTime - lastTap > 500) back = true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> step(hit, 1, 0); KeyEvent.KEYCODE_DPAD_LEFT -> step(hit, -1, 0); KeyEvent.KEYCODE_DPAD_UP -> step(hit, 0, 1); KeyEvent.KEYCODE_DPAD_DOWN -> step(hit, 0, -1); else -> return false }
        return true
    }
    @Synchronized private fun step(hit: Boolean, x: Int, y: Int) { if (hit) { stepX += x; stepY += y } }
    @Synchronized fun tapped(source: Int, t: Long) { if (t - lastTap < (if (source != lastSource) 250 else 40)) return; lastTap = t; lastSource = source; streak++ }
    /** Holds a tap back just long enough to see whether another follows. */
    @Synchronized fun drain(i: Intent) {
        i.tap = false; i.back = back; i.centre = false; back = false; i.stepX = stepX.coerceIn(-1, 1); i.stepY = stepY.coerceIn(-1, 1); stepX -= i.stepX; stepY -= i.stepY
        if (streak > 0 && (streak >= 3 || now() - lastTap > 270)) { when (streak) { 1 -> i.tap = true; 2 -> i.back = true; else -> i.centre = true }; streak = 0 }
    }
}

/** The 360 view: the head relative to wherever "forward" was last set. Row-major device-to-world in, column-major view basis out. */
class HeadPose {
    private val anchor = FloatArray(9); private val now = FloatArray(9); private var ready = false; val rel = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    fun sample(m: FloatArray) { if (m.any { !it.isFinite() }) return; m.copyInto(now); if (!ready) recentre() else solve() }
    fun recentre() { now.copyInto(anchor); ready = true; solve() }
    /** A head turned right by y and up by p, for tests and film. */
    fun fake(y: Float, p: Float) { val cy = cos(y); val sy = sin(y); val cp = cos(p); val sp = sin(p); floatArrayOf(cy, 0f, sy, -sy * sp, cp, cy * sp, -sy * cp, -sp, cy * cp).copyInto(rel) }
    private fun solve() { for (c in 0..2) for (r in 0..2) rel[c * 3 + r] = anchor[r] * now[c] + anchor[r + 3] * now[c + 3] + anchor[r + 6] * now[c + 6] }
}
class Head(context: Context) : SensorEventListener {
    private val sm = context.getSystemService(SensorManager::class.java); private val rot = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val latest = FloatArray(9); private var fresh = false; private val pose = HeadPose(); @Volatile var fake: FloatArray? = null; val available get() = rot != null; @Volatile private var centre = false
    fun start() { rot?.let { sm.registerListener(this, it, 8000) } }
    fun stop() = sm.unregisterListener(this)
    fun recentre() { centre = true }
    override fun onSensorChanged(e: SensorEvent) = synchronized(this) { SensorManager.getRotationMatrixFromVector(latest, e.values); fresh = true }
    override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
    fun drain(i: Intent) { val f = fake; if (f != null) pose.fake(f[0], f[1]) else { synchronized(this) { if (fresh) { pose.sample(latest); fresh = false } }; if (centre) pose.recentre() }; centre = false; i.basis = pose.rel }
}
