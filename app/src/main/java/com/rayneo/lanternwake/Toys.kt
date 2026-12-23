package com.rayneo.lanternwake

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** One jointed part from Blender, with this frame's copies of it: 3x4 matrix, tint, glow = 16 floats each. */
class Toy(val name: String, val px: Float, val py: Float, val pz: Float, val radius: Float, val firstIndex: Int, val count: Int) {
    @JvmField var data = FloatArray(16 * 8); @JvmField var n = 0
}
class ToyBox(bytes: ByteArray) {
    val toys = HashMap<String, Toy>(); val vertices: ByteBuffer; val indices: ByteBuffer
    init {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN); check(b.int == 0x31594F54) { "Not a toy box" }; val n = b.int; val nv = b.int; val ni = b.int
        repeat(n) { val s = ByteArray(b.short.toInt()); b.get(s); val x = b.float; val y = b.float; val z = b.float; val r = b.float; b.int; b.int; val fi = b.int; val c = b.int; val name = String(s); toys[name] = Toy(name, x, y, z, r, fi, c) }
        fun cut(len: Int): ByteBuffer { val d = ByteBuffer.allocateDirect(len).order(ByteOrder.nativeOrder()); d.put(bytes, b.position(), len); b.position(b.position() + len); d.position(0); return d }
        vertices = cut(nv * 20); indices = cut(ni * 4)
    }
    val all = toys.values.toList()
    operator fun get(n: String) = toys[n] ?: error("No toy called $n")
}

/** What a figure draws with: solid toys, and soft light that is added on top. */
class Bench(val box: ToyBox) {
    val m = Stack(); var t = 0f; var clock = 0f; var beat = 0f
    @JvmField var glow = FloatArray(9 * 6 * 1800); @JvmField var gn = 0
    var ex = 0f; var ey = 0f; var ez = 0f; private var fx = 0f; private var fy = 0f; private var fz = -1f; private val rgt = FloatArray(3); private val upv = FloatArray(3); private var cull = 1f
    var copies = 0; var fade = 1f; var pool = -99f
    fun begin(eye: FloatArray, right: FloatArray, up: FloatArray, fwd: FloatArray, tan: Float) { ex = eye[0]; ey = eye[1]; ez = eye[2]; right.copyInto(rgt); up.copyInto(upv); fx = fwd[0]; fy = fwd[1]; fz = fwd[2]; cull = tan; for (x in box.all) x.n = 0; gn = 0; copies = 0; m.reset(); fade = 1f }
    /** Inside a cone that covers both eyes, with room to spare. */
    fun sees(x: Float, y: Float, z: Float, r: Float, far: Float = FAR): Boolean { val dx = x - ex; val dy = y - ey; val dz = z - ez; val d = dx * fx + dy * fy + dz * fz; if (d < -r || d > far + r) return false; val q = dx * dx + dy * dy + dz * dz - d * d; val lim = max(0f, d) * cull + r * 1.7f + .12f; return q < lim * lim || pool > -90f && far <= FAR && mirrored(dx, 2 * pool - y - ey, dz, r) }
    /** Things out of sight above can still show in the water below. */
    private fun mirrored(dx: Float, dy: Float, dz: Float, r: Float): Boolean { val d = dx * fx + dy * fy + dz * fz; if (d < -r) return false; val q = dx * dx + dy * dy + dz * dz - d * d; val lim = max(0f, d) * cull + r * 1.7f; return q < lim * lim }
    inline fun at(x: Float, y: Float, z: Float, ry: Float = 0f, s: Float = 1f, f: () -> Unit) { m.push(); m.move(x, y, z); if (ry != 0f) m.ry(ry); if (s != 1f) m.size(s, s, s); f(); m.pop() }
    /** Turns about a part's own pivot. Whatever is drawn inside travels with it. */
    inline fun joint(p: Toy, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f, f: () -> Unit) { m.push(); m.move(p.px, p.py, p.pz); if (ry != 0f) m.ry(ry); if (rx != 0f) m.rx(rx); if (rz != 0f) m.rz(rz); m.move(-p.px, -p.py, -p.pz); f(); m.pop() }
    fun toy(p: Toy, tint: Int = 0xffffff, lit: Float = 0f, dim: Float = 1f) {
        val a = m.array; val o = m.top; val x = a[o] * p.px + a[o + 1] * p.py + a[o + 2] * p.pz + a[o + 3]; val y = a[o + 4] * p.px + a[o + 5] * p.py + a[o + 6] * p.pz + a[o + 7]; val z = a[o + 8] * p.px + a[o + 9] * p.py + a[o + 10] * p.pz + a[o + 11]
        val sx = a[o] * a[o] + a[o + 4] * a[o + 4] + a[o + 8] * a[o + 8]; val sy = a[o + 1] * a[o + 1] + a[o + 5] * a[o + 5] + a[o + 9] * a[o + 9]; val sz = a[o + 2] * a[o + 2] + a[o + 6] * a[o + 6] + a[o + 10] * a[o + 10]
        if (!sees(x, y, z, p.radius * sqrt(max(sx, max(sy, sz))))) return
        if (p.data.size < (p.n + 1) * 16) p.data = p.data.copyOf(p.data.size * 2); val d = p.data; val q = p.n++ * 16; System.arraycopy(a, o, d, q, 12); d[q + 3] = x; d[q + 7] = y; d[q + 11] = z
        val k = dim * fade; d[q + 12] = (tint shr 16 and 255) / 255f * k; d[q + 13] = (tint shr 8 and 255) / 255f * k; d[q + 14] = (tint and 255) / 255f * k; d[q + 15] = lit; copies++
    }
    fun part(p: Toy, rx: Float = 0f, ry: Float = 0f, rz: Float = 0f, tint: Int = 0xffffff, lit: Float = 0f) = joint(p, rx, ry, rz) { toy(p, tint, lit) }
    private fun v(x: Float, y: Float, z: Float, u: Float, w: Float, r: Float, g: Float, b: Float, k: Float) { val o = gn * 9; val d = glow; d[o] = x; d[o + 1] = y; d[o + 2] = z; d[o + 3] = u; d[o + 4] = w; d[o + 5] = r; d[o + 6] = g; d[o + 7] = b; d[o + 8] = k; gn++ }
    private fun room() = if (gn + 6 > glow.size / 9) false else true
    /** A soft pool of light facing the rider. */
    fun halo(x: Float, y: Float, z: Float, r: Float, c: Int, p: Float) { val wx = m.px(x, y, z); val wy = m.py(x, y, z); val wz = m.pz(x, y, z); haloAt(wx, wy, wz, r, c, p) }
    fun haloAt(x: Float, y: Float, z: Float, r: Float, c: Int, p: Float, far: Float = FAR) {
        if (p < .012f || !room() || !sees(x, y, z, r, far)) return; val k = min(p, 1.4f) * fade; val cr = (c shr 16 and 255) / 255f * k; val cg = (c shr 8 and 255) / 255f * k; val cb = (c and 255) / 255f * k; val f = if (far > FAR) 1f else 0f
        fun q(a: Float, b: Float) = v(x + (rgt[0] * a + upv[0] * b) * r, y + (rgt[1] * a + upv[1] * b) * r, z + (rgt[2] * a + upv[2] * b) * r, a, b, cr, cg, cb, f)
        q(-1f, -1f); q(1f, -1f); q(1f, 1f); q(-1f, -1f); q(1f, 1f); q(-1f, 1f)
    }
    /** A shaft of light between two points in the figure's own space. */
    fun beam(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, w0: Float, w1: Float, c: Int, p: Float, tail: Float = 0f) {
        if (p < .012f || !room()) return; val ax = m.px(x0, y0, z0); val ay = m.py(x0, y0, z0); val az = m.pz(x0, y0, z0); val bx = m.px(x1, y1, z1); val by = m.py(x1, y1, z1); val bz = m.pz(x1, y1, z1); if (!sees((ax + bx) / 2, (ay + by) / 2, (az + bz) / 2, .5f * sqrt((bx - ax).pow(2) + (by - ay).pow(2) + (bz - az).pow(2)))) return
        val dx = bx - ax; val dy = by - ay; val dz = bz - az; val vx = ax - ex; val vy = ay - ey; val vz = az - ez; var sx = dy * vz - dz * vy; var sy = dz * vx - dx * vz; var sz = dx * vy - dy * vx; val l = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-5f); sx /= l; sy /= l; sz /= l
        val k = min(p, 1.2f) * fade; val r = (c shr 16 and 255) / 255f * k; val g = (c shr 8 and 255) / 255f * k; val b = (c and 255) / 255f * k; val e = tail
        fun a(s: Float) = v(ax + sx * s * w0, ay + sy * s * w0, az + sz * s * w0, s, 0f, r, g, b, 0f)
        fun z(s: Float) = v(bx + sx * s * w1, by + sy * s * w1, bz + sz * s * w1, s, 0f, r * e, g * e, b * e, 0f)
        a(-1f); a(1f); z(1f); a(-1f); z(1f); z(-1f)
    }
    companion object { const val FAR = 27f }
}
