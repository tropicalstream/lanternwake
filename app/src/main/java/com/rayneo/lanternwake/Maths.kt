package com.rayneo.lanternwake

import kotlin.math.*

const val TAU = 6.2831855f
fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }
fun approach(a: Float, b: Float, rate: Float, dt: Float) = b + (a - b) * exp(-rate * dt)
fun wrap(d: Float, l: Float): Float { var x = d % l; if (x > l / 2) x -= l; if (x < -l / 2) x += l; return x }

/** Row-major 3x4 transforms on a stack that never allocates while the ride runs. */
class Stack {
    private val m = FloatArray(12 * 24); @JvmField var top = 0
    init { reset() }
    val array get() = m
    fun reset() { top = 0; m.fill(0f, 0, 12); m[0] = 1f; m[5] = 1f; m[10] = 1f }
    fun push() { System.arraycopy(m, top, m, top + 12, 12); top += 12 }
    fun pop() { top -= 12 }
    fun move(x: Float, y: Float, z: Float) { val t = top; for (r in 0..2) { val o = t + r * 4; m[o + 3] += m[o] * x + m[o + 1] * y + m[o + 2] * z } }
    fun size(x: Float, y: Float, z: Float) { val t = top; for (r in 0..2) { val o = t + r * 4; m[o] *= x; m[o + 1] *= y; m[o + 2] *= z } }
    private fun spin(a: Int, b: Int, th: Float) { if (th == 0f) return; val c = cos(th); val s = sin(th); val t = top; for (r in 0..2) { val o = t + r * 4; val p = m[o + a]; val q = m[o + b]; m[o + a] = p * c + q * s; m[o + b] = q * c - p * s } }
    fun rx(a: Float) = spin(1, 2, a); fun ry(a: Float) = spin(2, 0, a); fun rz(a: Float) = spin(0, 1, a)
    fun px(x: Float, y: Float, z: Float) = m[top] * x + m[top + 1] * y + m[top + 2] * z + m[top + 3]
    fun py(x: Float, y: Float, z: Float) = m[top + 4] * x + m[top + 5] * y + m[top + 6] * z + m[top + 7]
    fun pz(x: Float, y: Float, z: Float) = m[top + 8] * x + m[top + 9] * y + m[top + 10] * z + m[top + 11]
}

/** A closed loop measured in metres. Hills are heights along it. */
class Track(val length: Float, wobble: Float, phase: Float, private val hill: (Float) -> Float) {
    private val n = 1440; private val x = FloatArray(n + 1); private val z = FloatArray(n + 1); private val h = FloatArray(n + 1)
    init {
        val k = 7200; val px = DoubleArray(k + 1); val pz = DoubleArray(k + 1); val s = DoubleArray(k + 1)
        for (i in 0..k) { val a = 2 * PI * i / k; val r = 1 + wobble * sin(3 * a + phase) + wobble * .35 * sin(5 * a + 1.7 * phase); px[i] = r * cos(a); pz[i] = r * sin(a); if (i > 0) s[i] = s[i - 1] + hypot(px[i] - px[i - 1], pz[i] - pz[i - 1]) }
        val g = length / s[k]; var j = 0
        for (i in 0..n) { val w = s[k] * i / n; while (j < k - 1 && s[j + 1] < w) j++; val u = (w - s[j]) / (s[j + 1] - s[j]); x[i] = ((px[j] + (px[j + 1] - px[j]) * u) * g).toFloat(); z[i] = ((pz[j] + (pz[j + 1] - pz[j]) * u) * g).toFloat(); h[i] = hill(length * i / n) }
    }
    private fun read(a: FloatArray, s: Float): Float { var q = s % length; if (q < 0) q += length; val f = q / length * n; val i = min(n - 1, f.toInt()); return lerp(a[i], a[i + 1], f - i) }
    fun x(s: Float) = read(x, s); fun z(s: Float) = read(z, s); fun y(s: Float) = read(h, s)
    /** Heading such that a figure's -z runs along the track. */
    fun yaw(s: Float): Float { val dx = x(s + .6f) - x(s - .6f); val dz = z(s + .6f) - z(s - .6f); return atan2(-dx, -dz) }
    fun slope(s: Float) = atan2(y(s + .5f) - y(s - .5f), 1f)
}
