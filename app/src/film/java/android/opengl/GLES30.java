package android.opengl;
import java.nio.*;
import org.lwjgl.opengles.GLES32;
import org.lwjgl.system.MemoryUtil;
/** The app's renderer, talking to this computer's OpenGL ES driver instead of the glasses'. Only used to film. */
public class GLES30 {
    static long at(Buffer b) { return b == null ? 0L : MemoryUtil.memAddress0(b) + (long) b.position() * size(b); }
    static int size(Buffer b) { return b instanceof FloatBuffer || b instanceof IntBuffer ? 4 : b instanceof ShortBuffer ? 2 : 1; }
    static float[] cut(float[] v, int o, int n) { return o == 0 && v.length == n ? v : java.util.Arrays.copyOfRange(v, o, o + n); }
    public static void glActiveTexture(int a0) { GLES32.glActiveTexture(a0); }
    public static void glAttachShader(int a0, int a1) { GLES32.glAttachShader(a0, a1); }
    public static void glBindBuffer(int a0, int a1) { GLES32.glBindBuffer(a0, a1); }
    public static void glBindFramebuffer(int a0, int a1) { GLES32.glBindFramebuffer(a0, a1); }
    public static void glBindRenderbuffer(int a0, int a1) { GLES32.glBindRenderbuffer(a0, a1); }
    public static void glBindTexture(int a0, int a1) { GLES32.glBindTexture(a0, a1); }
    public static void glBindVertexArray(int a0) { GLES32.glBindVertexArray(a0); }
    public static void glBlendColor(float a0, float a1, float a2, float a3) { GLES32.glBlendColor(a0, a1, a2, a3); }
    public static void glBlendFunc(int a0, int a1) { GLES32.glBlendFunc(a0, a1); }
    public static void glBlitFramebuffer(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, int a8, int a9) { GLES32.glBlitFramebuffer(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9); }
    public static void glClear(int a0) { GLES32.glClear(a0); }
    public static void glClearColor(float a0, float a1, float a2, float a3) { GLES32.glClearColor(a0, a1, a2, a3); }
    public static void glCompileShader(int a0) { GLES32.glCompileShader(a0); }
    public static void glDepthFunc(int a0) { GLES32.glDepthFunc(a0); }
    public static void glDepthMask(boolean a0) { GLES32.glDepthMask(a0); }
    public static void glDisable(int a0) { GLES32.glDisable(a0); }
    public static void glDrawArrays(int a0, int a1, int a2) { GLES32.glDrawArrays(a0, a1, a2); }
    public static void glEnable(int a0) { GLES32.glEnable(a0); }
    public static void glEnableVertexAttribArray(int a0) { GLES32.glEnableVertexAttribArray(a0); }
    public static void glFramebufferRenderbuffer(int a0, int a1, int a2, int a3) { GLES32.glFramebufferRenderbuffer(a0, a1, a2, a3); }
    public static void glFramebufferTexture2D(int a0, int a1, int a2, int a3, int a4) { GLES32.glFramebufferTexture2D(a0, a1, a2, a3, a4); }
    public static void glGenerateMipmap(int a0) { GLES32.glGenerateMipmap(a0); }
    public static void glLineWidth(float a0) { GLES32.glLineWidth(a0); }
    public static void glLinkProgram(int a0) { GLES32.glLinkProgram(a0); }
    public static void glPixelStorei(int a0, int a1) { GLES32.glPixelStorei(a0, a1); }
    public static void glRenderbufferStorageMultisample(int a0, int a1, int a2, int a3, int a4) { GLES32.glRenderbufferStorageMultisample(a0, a1, a2, a3, a4); }
    public static void glScissor(int a0, int a1, int a2, int a3) { GLES32.glScissor(a0, a1, a2, a3); }
    public static void glTexParameteri(int a0, int a1, int a2) { GLES32.glTexParameteri(a0, a1, a2); }
    public static void glTexStorage2D(int a0, int a1, int a2, int a3, int a4) { GLES32.glTexStorage2D(a0, a1, a2, a3, a4); }
    public static void glUniform1f(int a0, float a1) { GLES32.glUniform1f(a0, a1); }
    public static void glUniform1i(int a0, int a1) { GLES32.glUniform1i(a0, a1); }
    public static void glUniform2f(int a0, float a1, float a2) { GLES32.glUniform2f(a0, a1, a2); }
    public static void glUniform3f(int a0, float a1, float a2, float a3) { GLES32.glUniform3f(a0, a1, a2, a3); }
    public static void glUniform4f(int a0, float a1, float a2, float a3, float a4) { GLES32.glUniform4f(a0, a1, a2, a3, a4); }
    public static void glUseProgram(int a0) { GLES32.glUseProgram(a0); }
    public static void glViewport(int a0, int a1, int a2, int a3) { GLES32.glViewport(a0, a1, a2, a3); }
    public static int glCheckFramebufferStatus(int a) { return GLES32.glCheckFramebufferStatus(a); }
    public static int glCreateShader(int a) { return GLES32.glCreateShader(a); }
    public static int glCreateProgram() { return GLES32.glCreateProgram(); }
    public static int glGetError() { return GLES32.glGetError(); }
    public static String glGetProgramInfoLog(int a) { return GLES32.glGetProgramInfoLog(a); }
    public static String glGetShaderInfoLog(int a) { return GLES32.glGetShaderInfoLog(a); }
    public static String glGetString(int a) { return GLES32.glGetString(a); }
    public static void glGenBuffers(int n, int[] v, int o) { int[] q = new int[n]; GLES32.glGenBuffers(q); System.arraycopy(q, 0, v, o, n); }
    public static void glGenFramebuffers(int n, int[] v, int o) { int[] q = new int[n]; GLES32.glGenFramebuffers(q); System.arraycopy(q, 0, v, o, n); }
    public static void glGenRenderbuffers(int n, int[] v, int o) { int[] q = new int[n]; GLES32.glGenRenderbuffers(q); System.arraycopy(q, 0, v, o, n); }
    public static void glGenTextures(int n, int[] v, int o) { int[] q = new int[n]; GLES32.glGenTextures(q); System.arraycopy(q, 0, v, o, n); }
    public static void glGenVertexArrays(int n, int[] v, int o) { int[] q = new int[n]; GLES32.glGenVertexArrays(q); System.arraycopy(q, 0, v, o, n); }
    public static void glDeleteBuffers(int n, int[] v, int o) { GLES32.glDeleteBuffers(java.util.Arrays.copyOfRange(v, o, o + n)); }
    public static void glDeleteVertexArrays(int n, int[] v, int o) { GLES32.glDeleteVertexArrays(java.util.Arrays.copyOfRange(v, o, o + n)); }
    public static void glGetProgramiv(int a, int b, int[] v, int o) { v[o] = GLES32.glGetProgrami(a, b); }
    public static void glGetShaderiv(int a, int b, int[] v, int o) { v[o] = GLES32.glGetShaderi(a, b); }
    public static int glGetUniformLocation(int a, String n) { return GLES32.glGetUniformLocation(a, n); }
    public static void glShaderSource(int s, String t) { GLES32.glShaderSource(s, t); }
    public static void glBufferData(int t, int n, Buffer b, int u) { GLES32.nglBufferData(t, n, at(b), u); }
    public static void glDrawElements(int m, int n, int t, int o) { GLES32.glDrawElements(m, n, t, (long) o); }
    public static void glDrawElementsInstanced(int m, int n, int t, int o, int k) { GLES32.glDrawElementsInstanced(m, n, t, (long) o, k); }
    public static void glInvalidateFramebuffer(int t, int n, int[] v, int o) { GLES32.glInvalidateFramebuffer(t, java.util.Arrays.copyOfRange(v, o, o + n)); }
    public static void glTexImage3D(int a, int b, int c, int d, int e, int f, int g, int h, int i, Buffer p) { GLES32.nglTexImage3D(a, b, c, d, e, f, g, h, i, at(p)); }
    public static void glTexSubImage2D(int a, int b, int c, int d, int e, int f, int g, int h, Buffer p) { GLES32.nglTexSubImage2D(a, b, c, d, e, f, g, h, at(p)); }
    public static void glUniform3fv(int l, int n, float[] v, int o) { GLES32.glUniform3fv(l, cut(v, o, n * 3)); }
    public static void glUniform4fv(int l, int n, float[] v, int o) { GLES32.glUniform4fv(l, cut(v, o, n * 4)); }
    public static void glUniformMatrix3fv(int l, int n, boolean t, float[] v, int o) { GLES32.glUniformMatrix3fv(l, t, cut(v, o, n * 9)); }
    public static void glUniformMatrix4fv(int l, int n, boolean t, float[] v, int o) { GLES32.glUniformMatrix4fv(l, t, cut(v, o, n * 16)); }
    public static void glVertexAttribPointer(int i, int n, int t, boolean z, int s, int o) { GLES32.glVertexAttribPointer(i, n, t, z, s, (long) o); }
    public static void glVertexAttribIPointer(int i, int n, int t, int s, int o) { GLES32.glVertexAttribIPointer(i, n, t, s, (long) o); }
    public static void glTexImage2D(int a, int b, int c, int d, int e, int f, int g, int h, Buffer p) { GLES32.nglTexImage2D(a, b, c, d, e, f, g, h, at(p)); }
    public static void glVertexAttribDivisor(int a, int b) { GLES32.glVertexAttribDivisor(a, b); }
    public static void glGetIntegerv(int a, int[] v, int o) { v[o] = GLES32.glGetInteger(a); }
    public static void glRenderbufferStorage(int a, int b, int c, int d) { GLES32.glRenderbufferStorage(a, b, c, d); }
}
