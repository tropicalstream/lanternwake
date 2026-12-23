package android.graphics;
public class Bitmap { public enum Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888 } public static Bitmap createBitmap(int w, int h, Config c) { return new Bitmap(); } public void eraseColor(int c) {} }
