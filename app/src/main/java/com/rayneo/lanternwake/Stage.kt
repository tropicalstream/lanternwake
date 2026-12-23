package com.rayneo.lanternwake

import android.opengl.GLES30.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*

interface Scribe { fun paint(h: Hud, rgba: ByteBuffer) }

/** Draws the show twice, side by side. Black stays black, because on a waveguide black is clear glass. */
class Stage(private val box: ToyBox, private val scribe: Scribe, private val MW: Int = 512, private val MH: Int = 384) {
    private var w = 1280; private var h = 480; private var solid = 0; private var light = 0; private var wet = 0; private var page = 0; private var mirror = 0; private var mirrorLight = 0; private val buf = IntArray(5); private val vao = IntArray(4); private val tex = IntArray(3); private val fbo = IntArray(1); private val rbo = IntArray(1); private val rvp = FloatArray(16); private val home = IntArray(1); private val rivers = HashMap<Ride, IntArray>()
    private var inst: FloatBuffer = floats(1 shl 16); private var glowBuf: FloatBuffer = floats(9 * 6 * 1800); private val pixels = ByteBuffer.allocateDirect(640 * 480 * 4).order(ByteOrder.nativeOrder()); private var stamp = -1; private val vp = FloatArray(16); private val loc = HashMap<Long, Int>()
    var triangles = 0; var copies = 0
    private fun floats(n: Int) = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private fun u(p: Int, n: String) = loc.getOrPut(p.toLong() shl 32 or (n.hashCode().toLong() and 0xffffffffL)) { glGetUniformLocation(p, n) }
    private fun program(v: String, f: String): Int { val p = glCreateProgram(); for ((src, k) in listOf(v to GL_VERTEX_SHADER, f to GL_FRAGMENT_SHADER)) { val sh = glCreateShader(k); glShaderSource(sh, "#version 300 es\nprecision highp float;\n$src"); glCompileShader(sh); val ok = IntArray(1); glGetShaderiv(sh, GL_COMPILE_STATUS, ok, 0); check(ok[0] != 0) { glGetShaderInfoLog(sh) }; glAttachShader(p, sh) }; glLinkProgram(p); val ok = IntArray(1); glGetProgramiv(p, GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { glGetProgramInfoLog(p) }; return p }

    fun create(rides: List<Ride>) {
        loc.clear(); rivers.clear(); stamp = -1; solid = program(SOLID_V, SOLID_F); light = program(LIGHT_V, LIGHT_F); wet = program(WET_V, WET_F); mirror = program("#define MIRROR\n$SOLID_V", "#define MIRROR\n$SOLID_F"); mirrorLight = program("#define MIRROR\n$LIGHT_V", LIGHT_F); page = program(PAGE_V, PAGE_F); glGenBuffers(5, buf, 0); glGenVertexArrays(4, vao, 0)
        glBindVertexArray(vao[0]); glBindBuffer(GL_ARRAY_BUFFER, buf[0]); box.vertices.position(0); glBufferData(GL_ARRAY_BUFFER, box.vertices.capacity(), box.vertices, GL_STATIC_DRAW); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buf[1]); box.indices.position(0); glBufferData(GL_ELEMENT_ARRAY_BUFFER, box.indices.capacity(), box.indices, GL_STATIC_DRAW)
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 20, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 4, GL_BYTE, true, 20, 12); glEnableVertexAttribArray(2); glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, 20, 16); for (i in 3..6) { glEnableVertexAttribArray(i); glVertexAttribDivisor(i, 1) }
        glBindVertexArray(vao[1]); glBindBuffer(GL_ARRAY_BUFFER, buf[3]); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 36, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 2, GL_FLOAT, false, 36, 12); glEnableVertexAttribArray(2); glVertexAttribPointer(2, 4, GL_FLOAT, false, 36, 20)
        for (r in rides) if (r.water) river(r)
        glBindVertexArray(0); glGenTextures(3, tex, 0); pool(); glBindTexture(GL_TEXTURE_2D, tex[0]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 640, 480, 0, GL_RGBA, GL_UNSIGNED_BYTE, null); for ((k, v) in listOf(GL_TEXTURE_MIN_FILTER to GL_LINEAR, GL_TEXTURE_MAG_FILTER to GL_LINEAR, GL_TEXTURE_WRAP_S to GL_CLAMP_TO_EDGE, GL_TEXTURE_WRAP_T to GL_CLAMP_TO_EDGE)) glTexParameteri(GL_TEXTURE_2D, k, v)
    }
    /** The mirror the water reflects, and a tile holding ripples (slope in red and green, height in blue) and the bright web that sunlight or lamplight draws under water (alpha). */
    private fun pool() {
        glGetIntegerv(GL_FRAMEBUFFER_BINDING, home, 0); glGenFramebuffers(1, fbo, 0); glGenRenderbuffers(1, rbo, 0)
        glBindTexture(GL_TEXTURE_2D, tex[1]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, MW, MH, 0, GL_RGBA, GL_UNSIGNED_BYTE, null); for ((k, v) in listOf(GL_TEXTURE_MIN_FILTER to GL_LINEAR, GL_TEXTURE_MAG_FILTER to GL_LINEAR, GL_TEXTURE_WRAP_S to GL_CLAMP_TO_EDGE, GL_TEXTURE_WRAP_T to GL_CLAMP_TO_EDGE)) glTexParameteri(GL_TEXTURE_2D, k, v)
        glBindRenderbuffer(GL_RENDERBUFFER, rbo[0]); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, MW, MH); glBindFramebuffer(GL_FRAMEBUFFER, fbo[0]); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex[1], 0); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, rbo[0]); check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "No mirror" }; glBindFramebuffer(GL_FRAMEBUFFER, home[0])
        val n = 256; val rnd = kotlin.random.Random(9); val waves = Array(34) { val k = 2 + (it * it) / 60; val a = rnd.nextFloat() * TAU; floatArrayOf((cos(a) * k).roundToInt().toFloat(), (sin(a) * k).roundToInt().toFloat(), rnd.nextFloat() * TAU, 1f / (1.5f + k)) }; val h = FloatArray(n * n); val wx = Array(waves.size) { w -> FloatArray(n) { TAU * waves[w][0] * it / n } }
        for (y in 0 until n) for (w in waves.indices) { val v = waves[w]; val py = TAU * v[1] * y / n + v[2]; val x0 = wx[w]; for (x in 0 until n) { val q = sin(x0[x] + py); h[y * n + x] += v[3] * (1f - abs(q)) } }
        val cells = 9; val px = FloatArray(cells * cells) { rnd.nextFloat() }; val pz = FloatArray(cells * cells) { rnd.nextFloat() }; val lo = h.min(); val hi = h.max(); val b = ByteBuffer.allocateDirect(n * n * 4)
        for (y in 0 until n) for (x in 0 until n) { fun at(i: Int, j: Int) = h[(j and 255) * n + (i and 255)]
            val sx = (at(x + 1, y) - at(x - 1, y)) * 2.6f; val sy = (at(x, y + 1) - at(x, y - 1)) * 2.6f; val gx = x * cells / n.toFloat(); val gy = y * cells / n.toFloat(); var d1 = 9f; var d2 = 9f
            for (j in -1..1) for (i in -1..1) { val cx = floor(gx).toInt() + i; val cy = floor(gy).toInt() + j; val c = ((cy + cells) % cells) * cells + (cx + cells) % cells; val d = hypot(cx + px[c] - gx, cy + pz[c] - gy); if (d < d1) { d2 = d1; d1 = d } else if (d < d2) d2 = d }
            fun put(v: Float) = b.put((v.coerceIn(0f, 1f) * 255).toInt().toByte())
            put(.5f + sx); put(.5f + sy); put((h[y * n + x] - lo) / (hi - lo)); put((1f - (d2 - d1) * 2.1f).coerceAtLeast(0f).pow(2.2f)) }
        b.position(0); glBindTexture(GL_TEXTURE_2D, tex[2]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, n, n, 0, GL_RGBA, GL_UNSIGNED_BYTE, b); glGenerateMipmap(GL_TEXTURE_2D); for ((k, v) in listOf(GL_TEXTURE_MIN_FILTER to GL_LINEAR_MIPMAP_LINEAR, GL_TEXTURE_MAG_FILTER to GL_LINEAR, GL_TEXTURE_WRAP_S to GL_REPEAT, GL_TEXTURE_WRAP_T to GL_REPEAT)) glTexParameteri(GL_TEXTURE_2D, k, v)
    }
    /** The canal follows the track, widening into the harbour and pouring down the slide. Each point knows how far across and along it lies, how steep it is, and how churned. */
    private fun river(r: Ride) {
        val n = (r.track.length / STEP).toInt(); val f = floats((n + 1) * ACROSS * 8); val churn = FloatArray(n + 1); for (i in 0..n) for (k in 0..24) { val q = max(0f, -r.track.slope(i * STEP - k * STEP)); churn[i] = max(churn[i], q * exp(-k * STEP / 2.2f)) }
        for (i in 0..n) { val s = i * STEP; val a = r.track.yaw(s); val bend = wrap(r.track.yaw(s + 1f) - r.track.yaw(s - 1f), TAU) / 2f; for (j in 0 until ACROSS) { val inner = (j - 2) * 2f / (ACROSS - 5) - 1; val sd = if (j < ACROSS / 2) -1f else 1f; val out = when (j) { 0, ACROSS - 1 -> 1.5f; 1, ACROSS - 2 -> .4f; else -> 0f }
            // On the inside of a bend the water stops short of the centre of the curve, so it never folds over itself
            val room = if (bend * sd < -.001f) .8f / abs(bend) - 1.5f else 99f; val hw = min(r.half(s) + .3f, room); val t = if (out > 0f) sd * (1 + out) else inner; val x = if (out > 0f) sd * (hw + out) else inner * hw; f.put(r.track.x(s) + cos(a) * x).put(r.track.y(s) + out * .09f).put(r.track.z(s) - sin(a) * x).put(t).put(max(0f, -r.track.slope(s))).put(x).put(s).put(churn[i]) } }; f.position(0)
        val ix = ByteBuffer.allocateDirect(n * (ACROSS - 1) * 24).order(ByteOrder.nativeOrder()).asIntBuffer(); for (i in 0 until n) for (j in 0 until ACROSS - 1) { val a = i * ACROSS + j; ix.put(a).put(a + 1).put(a + ACROSS).put(a + 1).put(a + ACROSS + 1).put(a + ACROSS) }; ix.position(0)
        val v = IntArray(1); glGenVertexArrays(1, v, 0); val b = IntArray(2); glGenBuffers(2, b, 0); glBindVertexArray(v[0]); glBindBuffer(GL_ARRAY_BUFFER, b[0]); glBufferData(GL_ARRAY_BUFFER, f.capacity() * 4, f, GL_STATIC_DRAW); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b[1]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, ix.capacity() * 4, ix, GL_STATIC_DRAW); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 32, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 2, GL_FLOAT, false, 32, 12); glEnableVertexAttribArray(2); glVertexAttribPointer(2, 3, GL_FLOAT, false, 32, 20); rivers[r] = intArrayOf(v[0], n)
    }
    private fun solids(@Suppress("UNUSED_PARAMETER") p: Int) { glBindVertexArray(vao[0]); glBindBuffer(GL_ARRAY_BUFFER, buf[2]); var o = 0; for (t in box.all) if (t.n > 0) { for (i in 0..3) glVertexAttribPointer(3 + i, 4, GL_FLOAT, false, 64, o * 64 + i * 16); glDrawElementsInstanced(GL_TRIANGLES, t.count, GL_UNSIGNED_INT, t.firstIndex * 4, t.n); o += t.n; triangles += t.count / 3 * t.n } }
    private fun glows(p: Int, v: Gaze) { glUniform1f(u(p, "uGlow"), v.glow); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE); glDepthMask(false); glBindVertexArray(vao[1]); glDrawArrays(GL_TRIANGLES, 0, show!!.bench.gn); glDepthMask(true); glDisable(GL_BLEND) }
    private var show: Show? = null
    /** The scene upside down, seen from between the eyes, for the water to break up and hand back. */
    private fun reflect(v: Gaze) {
        matrix(v, 0f, v.aspect, 1.14f); vp.copyInto(rvp); glBindFramebuffer(GL_FRAMEBUFFER, fbo[0]); glViewport(0, 0, MW, MH); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        glUseProgram(mirror); common(mirror, v); plain(mirror); glUniform1f(u(mirror, "uPool"), v.pool); glUniform3f(u(mirror, "uLamp"), v.lamp[0], v.lamp[1], v.lamp[2]); solids(mirror)
        if (show!!.bench.gn > 0) { glUseProgram(mirrorLight); common(mirrorLight, v); plain(mirrorLight); glUniform1f(u(mirrorLight, "uPool"), v.pool); glows(mirrorLight, v) }
        glBindFramebuffer(GL_FRAMEBUFFER, home[0])
    }
    /** Colours are graded once, when the water itself is drawn. */
    private fun plain(p: Int) { glUniform4f(u(p, "uTint"), 1f, 1f, 1f, 1f); glUniform1f(u(p, "uGain"), 1f) }
    fun size(width: Int, height: Int) { w = width; h = height }
    fun draw(show: Show) {
        this.show = show; val v = show.view; val b = show.bench; glDepthMask(true); glDisable(GL_SCISSOR_TEST); glClearColor(0f, 0f, 0f, 1f); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDisable(GL_CULL_FACE); glDisable(GL_BLEND)
        var n = 0; for (t in box.all) n += t.n; if (inst.capacity() < n * 16) inst = floats(n * 24); inst.position(0); for (t in box.all) if (t.n > 0) inst.put(t.data, 0, t.n * 16); inst.position(0); glBindBuffer(GL_ARRAY_BUFFER, buf[2]); glBufferData(GL_ARRAY_BUFFER, max(64, n * 64), inst, GL_STREAM_DRAW)
        glowBuf.position(0); glowBuf.put(b.glow, 0, b.gn * 9); glowBuf.position(0); glBindBuffer(GL_ARRAY_BUFFER, buf[3]); glBufferData(GL_ARRAY_BUFFER, max(36, b.gn * 36), glowBuf, GL_STREAM_DRAW)
        if (show.hud.stamp != stamp) { stamp = show.hud.stamp; pixels.position(0); scribe.paint(show.hud, pixels); pixels.position(0); glBindTexture(GL_TEXTURE_2D, tex[0]); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 640, 480, GL_RGBA, GL_UNSIGNED_BYTE, pixels) }
        triangles = 0; copies = n; val half = w / 2; val river = rivers[show.park.rides[show.ride]]; if (river != null) reflect(v)
        glViewport(0, 0, w, h); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        for (e in 0..1) {
            glViewport(e * half, 0, half, h); matrix(v, if (e == 0) -.5f else .5f, half / h.toFloat())
            glUseProgram(solid); common(solid, v); glUniform3f(u(solid, "uLamp"), v.lamp[0], v.lamp[1], v.lamp[2]); solids(solid)
            if (river != null) { glUseProgram(wet); common(wet, v); glUniformMatrix4fv(u(wet, "uRVP"), 1, false, rvp, 0); glUniform1f(u(wet, "uTime"), b.clock % 1000f); glUniform1f(u(wet, "uBeat"), v.beat); glUniform1f(u(wet, "uPool"), v.pool); glUniform4f(u(wet, "uBoat"), v.boat[0], v.boat[1], v.boat[2], v.boat[3]); glUniform2f(u(wet, "uRun"), v.boat[4], v.boat[5])
                for (i in 0..5) { val q = i * 7; glUniform3f(u(wet, LP[i]), v.lights[q], v.lights[q + 1], v.lights[q + 2]); glUniform3f(u(wet, LC[i]), v.lights[q + 3], v.lights[q + 4], v.lights[q + 5]) }
                glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tex[1]); glUniform1i(u(wet, "uMirror"), 0); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, tex[2]); glUniform1i(u(wet, "uRipple"), 1); glActiveTexture(GL_TEXTURE0); glBindVertexArray(river[0])
                val rows = river[1]; val from = ((show.s - 23f) / STEP).toInt(); val to = ((show.s + 28f) / STEP).toInt()
                fun strip(a: Int, z: Int) { if (z > a) glDrawElements(GL_TRIANGLES, (z - a) * (ACROSS - 1) * 6, GL_UNSIGNED_INT, a * (ACROSS - 1) * 24) }
                strip(max(0, from), min(rows, to)); if (from < 0) strip(rows + from, rows); if (to > rows) strip(0, to - rows) }
            if (b.gn > 0) { glUseProgram(light); common(light, v); glows(light, v) }
            if (show.hud.alpha > .01f) { glUseProgram(page); glDisable(GL_DEPTH_TEST); glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); glUniform1f(u(page, "uA"), show.hud.alpha); glUniform1f(u(page, "uShift"), if (v.sep == 0f) 0f else if (e == 0) .009f else -.009f); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tex[0]); glUniform1i(u(page, "uT"), 0); glBindVertexArray(vao[2]); glDrawArrays(GL_TRIANGLES, 0, 6); glDisable(GL_BLEND); glEnable(GL_DEPTH_TEST) }
        }
        glBindVertexArray(0)
    }
    private fun common(p: Int, v: Gaze) { glUniformMatrix4fv(u(p, "uVP"), 1, false, vp, 0); glUniform3f(u(p, "uEye"), v.eye[0], v.eye[1], v.eye[2]); glUniform4f(u(p, "uTint"), v.tint[0], v.tint[1], v.tint[2], v.sat); glUniform1f(u(p, "uGain"), v.gain * v.fade) }
    /** Each eye sits half the spacing aside, with its frustum sheared so both agree at the focus distance. */
    private fun matrix(v: Gaze, side: Float, aspect: Float, wide: Float = 1f) {
        val e = side * v.sep; val ty = 1f / (v.tanY * wide); val tx = ty / aspect; val ex = v.eye[0] + v.right[0] * e; val ey = v.eye[1] + v.right[1] * e; val ez = v.eye[2] + v.right[2] * e; val near = .12f; val far = 100f; val a = (far + near) / (near - far); val c = 2 * far * near / (near - far); val sh = -e / v.focus * tx
        val rows = arrayOf(v.right, v.up, v.back); val d = FloatArray(3) { -(rows[it][0] * ex + rows[it][1] * ey + rows[it][2] * ez) }
        for (k in 0..3) { val r = if (k < 3) v.right[k] else d[0]; val q = if (k < 3) v.up[k] else d[1]; val z = if (k < 3) v.back[k] else d[2]; vp[k * 4] = r * tx + z * sh; vp[k * 4 + 1] = q * ty; vp[k * 4 + 2] = z * a + (if (k == 3) c else 0f); vp[k * 4 + 3] = -z }
    }
    private companion object {
        const val STEP = .25f; const val ACROSS = 19
        val LP = Array(6) { "uLP[$it]" }; val LC = Array(6) { "uLC[$it]" }
        const val TONE = "uniform vec4 uTint; uniform float uGain; vec3 tone(vec3 c){ float l=dot(c,vec3(.3,.55,.15)); c=max(vec3(0.),mix(vec3(l),c,uTint.w))*uTint.rgb*uGain; return c/(1.+.34*c); }\n"
        const val SOLID_V = """layout(location=0) in vec3 pos; layout(location=1) in vec4 nrm; layout(location=2) in vec4 col; layout(location=3) in vec4 r0; layout(location=4) in vec4 r1; layout(location=5) in vec4 r2; layout(location=6) in vec4 tint;
uniform mat4 uVP; uniform vec3 uEye; uniform vec3 uLamp; out vec3 vC;
#ifdef MIRROR
uniform float uPool; out float vUp;
#endif
void main(){ vec3 w=vec3(dot(r0.xyz,pos)+r0.w,dot(r1.xyz,pos)+r1.w,dot(r2.xyz,pos)+r2.w); mat3 M=mat3(r0.x,r1.x,r2.x,r0.y,r1.y,r2.y,r0.z,r1.z,r2.z); vec3 k=vec3(dot(M[0],M[0]),dot(M[1],M[1]),dot(M[2],M[2]));
 vec3 n=normalize(M*(nrm.xyz/max(k,vec3(1e-8)))); vec3 v=uEye-w; float d=length(v); v/=d; if(dot(n,v)<0.) n=-n; vec3 c=col.rgb*tint.rgb; c*=c*.35+.65; float glow=max(0.,col.a+tint.w);
 vec3 l=uLamp-w; float ld=dot(l,l); float lamp=max(0.,dot(n,l)/sqrt(ld)*.8+.2)/(1.+.035*ld); float key=max(0.,dot(n,normalize(v+vec3(0.,.75,0.)))); float rim=1.-max(0.,dot(n,v)); rim*=rim*rim;
 vec3 lit=vec3(.17,.18,.22)*(1.+.7*n.y)+vec3(1.,.9,.74)*(.52*key+.75*lamp)+vec3(.45,.55,.75)*rim*.42;
 vC=(c*lit+c*glow*.8)*smoothstep(27.,9.,d);
#ifdef MIRROR
 vUp=w.y-uPool; w.y=2.*uPool-w.y;
#endif
 gl_Position=uVP*vec4(w,1.); }"""
        const val SOLID_F = "in vec3 vC; out vec4 o;\n#ifdef MIRROR\nin float vUp;\n#endif\n$TONE void main(){\n#ifdef MIRROR\nif(vUp<-.03) discard;\n#endif\n o=vec4(tone(vC),1.); }"
        const val LIGHT_V = """layout(location=0) in vec3 pos; layout(location=1) in vec2 uv; layout(location=2) in vec4 col; uniform mat4 uVP; uniform vec3 uEye; out vec2 vU; out vec3 vC;
#ifdef MIRROR
uniform float uPool;
#endif
void main(){ vec3 w=pos; vU=uv; float d=distance(pos,uEye); vC=col.rgb*mix(smoothstep(27.,8.,d)*smoothstep(.25,1.3,d),1.,col.a);
#ifdef MIRROR
 w.y=2.*uPool-w.y;
#endif
 gl_Position=uVP*vec4(w,1.); }"""
        const val LIGHT_F = "in vec2 vU; in vec3 vC; out vec4 o; uniform float uGlow; $TONE void main(){ float a=max(0.,1.-dot(vU,vU)); o=vec4(tone(vC*a*a*a*uGlow),0.); }"
        const val WET_V = """layout(location=0) in vec3 pos; layout(location=1) in vec2 st; layout(location=2) in vec3 fl; uniform mat4 uVP; uniform mat4 uRVP; uniform float uTime; out vec3 vW; out vec2 vS; out vec3 vF; out vec4 vR;
void main(){ vec3 w=pos; float calm=max(0.,1.-st.x*st.x); w.y+=calm*(.020*sin(fl.y*1.9-uTime*1.7+fl.x)+.014*sin(fl.x*2.7+fl.y*.8+uTime*1.3)+.05*fl.z*sin(fl.y*5.-uTime*9.+fl.x*3.)); vW=w; vS=st; vF=fl; vR=uRVP*vec4(pos,1.); gl_Position=uVP*vec4(w,1.); }"""
        /** Still water is mostly mirror far off and mostly window close by. Everything here follows from that. */
        const val WET_F = """in vec3 vW; in vec2 vS; in vec3 vF; in vec4 vR; out vec4 o; uniform vec3 uEye; uniform float uTime; uniform float uBeat; uniform float uPool; uniform vec4 uBoat; uniform vec2 uRun; uniform sampler2D uMirror; uniform sampler2D uRipple; uniform vec3 uLP[6]; uniform vec3 uLC[6]; $TONE
void main(){ float t=uTime; vec2 f=vF.xy; float shore=abs(vS.x)-1.;
 if(shore>0.){ vec4 g=texture(uRipple,f*.62); vec4 g2=texture(uRipple,f*1.9+.3); float de=distance(uEye,vW); vec3 lm=vec3(.16,.17,.19); for(int i=0;i<6;i++){ vec3 l=uLP[i]-vW; lm+=uLC[i]*1.5/(1.+.8*dot(l,l)); } float stones=(1.-.85*g2.a)*(.6+.4*g.z); vec3 earth=mix(vec3(.20,.15,.10),vec3(.16,.24,.10),smoothstep(.12,.55,shore+.5*(g.z-.5)))*(.45+.75*stones); float wet=smoothstep(.26,.04,shore+.12*(g.z-.5)+.02*sin(t*1.1+f.y*2.)); vec3 e=earth*lm*(1.-.45*wet)+wet*vec3(.10,.14,.15)*(.3+g2.z)*lm.g; o=vec4(tone(e*(1.-smoothstep(.35,1.5,shore))*smoothstep(26.,9.,de)),1.); return; } float fast=smoothstep(.05,.35,vS.y); float churn=smoothstep(.04,.45,vF.z); vec3 v=uEye-vW; float d=length(v); v/=d;
 vec4 a=texture(uRipple,vec2(f.x*.17+.013*t,(f.y-t*.26)*.17)); vec4 b=texture(uRipple,vec2(f.x*.41-.021*t,(f.y-t*.42)*.37+.31)); vec4 c=texture(uRipple,vW.xz*.93+t*vec2(.045,-.037)); vec4 r=texture(uRipple,vec2(f.x*.55,(f.y-t*3.1)*.16)); vec4 r2=texture(uRipple,vec2(f.x*.9+.4,(f.y-t*4.3)*.23));
 float near=smoothstep(16.,4.,d); vec2 n=(a.xy-.5)*1.1+(b.xy-.5)*.85+(c.xy-.5)*.6*near; n=mix(n,(r.xy-.5)*3.+(r2.xy-.5)*2.,max(fast,churn*.7));
 vec2 q=vW.xz-uBoat.xy; float ahead=dot(q,uBoat.zw); float side=dot(q,vec2(-uBoat.w,uBoat.z)); float aft=1.9-ahead; float arm=.42+aft*.36; float off=(abs(side)-arm)/(.16+.07*max(aft,0.)); float wake=exp(-off*off)*smoothstep(0.,.7,aft)*exp(-max(aft,0.)*.17)*uRun.x; float ring=sin(aft*5.5-t*3.)*exp(-abs(side)*.7)*smoothstep(2.2,3.4,aft)*exp(-max(aft-3.,0.)*.22)*uRun.x; n+=vec2(sign(side)*wake*.55,ring*.16);
 float lapping=1.-abs(vS.x); vec3 N=normalize(vec3(n.x*.42,1.,n.y*.42)); float nv=max(.0,dot(N,v)); float fres=.05+.95*pow(1.-nv,3.6);
 vec2 uv=vR.xy/vR.w*.5+.5; vec2 push=vec2(n.x*.055,n.y*.10)*min(1.,2.2/(d*.35+.4)); vec3 m=texture(uMirror,uv+push).rgb*.5+texture(uMirror,uv+push*1.9+vec2(0.,.012)).rgb*.3+texture(uMirror,uv+push*.4-vec2(0.,.016)).rgb*.2; m*=smoothstep(.9,.25,abs(vW.y-uPool))*(1.-.8*fast);
 vec3 sky=mix(vec3(.035,.075,.105),vec3(.10,.16,.20),smoothstep(.35,.8,a.z*.6+b.z*.4))*(1.+.12*uBeat);
 vec2 deep=f*.36+n*.05-v.xz*.10; float web=min(texture(uRipple,deep+vec2(.021,.017)*t).a,texture(uRipple,deep*1.13+vec2(-.018,.013)*t+.4).a); float shallow=smoothstep(.75,.0,lapping);
 vec3 lamp=vec3(0.); vec3 spark=vec3(0.); vec3 R=reflect(-v,N); for(int i=0;i<6;i++){ vec3 l=uLP[i]-vW; float k=dot(l,l); vec3 h=l/sqrt(k); lamp+=uLC[i]/(1.+.55*k); spark+=uLC[i]*pow(max(0.,dot(R,h)),140.)*1.15/(1.+.04*k); }
 vec3 body=mix(vec3(.010,.075,.088),vec3(.045,.17,.155),shallow*.8+.3*a.z)*(.55+.45*nv); body+=vec3(.14,.34,.31)*web*(.34+.5*shallow)*(.35+1.7*lamp)*nv; body+=lamp*vec3(.10,.20,.17);
 vec3 col=mix(body,sky+m*1.12,fres)+min(spark,vec3(.55)); float glint=smoothstep(.80,.97,b.z*.55+c.z*.45); col+=vec3(.30,.40,.44)*glint*(.25+.75*fres)*(.25+.75*near);
 float froth=texture(uRipple,f*.62+n*.06+vec2(0.,-t*.05)).z*.6+c.z*.4; float foam=smoothstep(.13,.0,lapping+.10*(b.z-.5)+.025*sin(t*1.3+f.y*2.))*smoothstep(.42,.62,froth)*.55; foam+=wake*smoothstep(.40,.70,froth)*.85; foam+=smoothstep(.30,.0,abs(abs(side)-.86))*smoothstep(2.1,1.6,abs(ahead))*smoothstep(.35,.65,froth)*(.18+.4*uRun.x);
 float white=r.z*.55+r2.z*.45; foam+=fast*smoothstep(.42,.66,white)*.9+churn*(1.-fast)*smoothstep(.46,.68,white*.5+froth*.5)*.95; foam=min(foam,1.);
 col=mix(col,vec3(.50,.62,.64)*(.55+.9*min(1.,lamp.g+lamp.r)),foam); o=vec4(tone(col*smoothstep(27.,10.,d)),1.); }"""
        const val PAGE_V = "uniform float uShift; out vec2 vU; void main(){ int i=gl_VertexID; vec2 q=vec2((i==1||i==2||i==4)?1.:0.,(i==2||i==4||i==5)?1.:0.); vU=vec2(q.x,1.-q.y); gl_Position=vec4(q*2.-1.+vec2(uShift,0.),0.,1.); }"
        const val PAGE_F = "in vec2 vU; out vec4 o; uniform sampler2D uT; uniform float uA; void main(){ o=texture(uT,vU)*uA; }"
    }
}
