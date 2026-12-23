package lampblack;
import java.awt.*; import java.awt.image.*; import java.io.File;
/** Text and PNG for the Mac camera. A separate jar because Android's compile classpath has no java.awt. */
public class Pen {
    static BufferedImage im; static Graphics2D g;
    public static void begin() { im = new BufferedImage(640, 480, BufferedImage.TYPE_INT_ARGB_PRE); g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
    public static void box(float x, float y, float w, float h, float r, int c) { g.setColor(new Color(c, true)); g.fillRoundRect((int) x, (int) y, (int) w, (int) h, (int) r * 2, (int) r * 2); }
    public static void text(String s, float x, float y, float size, int c, int align, boolean bold) { g.setFont(new Font("Helvetica Neue", bold ? Font.BOLD : Font.PLAIN, 10).deriveFont(size)); g.setColor(new Color(c, true)); float l = g.getFontMetrics().stringWidth(s); g.drawString(s, x - (align == 1 ? l / 2 : align == 2 ? l : 0), y); }
    public static int[] end() { return ((DataBufferInt) im.getRaster().getDataBuffer()).getData(); }
    public static void sheet(int[][] pics, String[] names, int w, int h, int cols, String path) throws Exception { int rows = (pics.length + cols - 1) / cols; BufferedImage s = new BufferedImage(w * cols, h * rows, BufferedImage.TYPE_INT_RGB); for (int k = 0; k < pics.length; k++) s.setRGB(k % cols * w, k / cols * h, w, h, pics[k], 0, w); Graphics2D q = s.createGraphics(); q.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); q.setColor(new Color(140, 140, 140)); q.setFont(new Font("Helvetica Neue", 0, 14)); for (int k = 0; k < names.length; k++) if (names[k].length() > 1) q.drawString(names[k], k % cols * w + 8, k / cols * h + 18); javax.imageio.ImageIO.write(s, "png", new File(path)); }
    /** Points along a word, evenly spread, as x,y pairs about one unit high: where the fireflies will settle. */
    public static float[] dots(String word, String font, float gap) {
        Font f = new Font(font, Font.PLAIN, 200); BufferedImage t = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB); java.awt.font.GlyphVector v = f.createGlyphVector(t.createGraphics().getFontRenderContext(), word); Shape o = v.getOutline(); Rectangle r = o.getBounds(); java.util.ArrayList<float[]> p = new java.util.ArrayList<>(); float g = gap * 200;
        for (int row = 0; row * g * .87f < r.height + g; row++) for (float x = r.x + (row % 2) * g / 2; x < r.x + r.width; x += g) { float y = r.y + row * g * .87f; if (o.contains(x - g * .22, y - g * .22, g * .44, g * .44)) p.add(new float[]{x, y}); }
        p.sort((a, b) -> Float.compare(a[0], b[0])); float[] d = new float[p.size() * 2]; for (int i = 0; i < p.size(); i++) { d[2 * i] = (p.get(i)[0] - r.x - r.width / 2f) / 200f; d[2 * i + 1] = -(p.get(i)[1] - r.y - r.height / 2f) / 200f; } return d;
    }
    /** One crisp line of type over a finished picture. */
    public static void line(int[] rgb, int w, int h, String s, String font, float size, float cx, float cy, float alpha, int color) {
        if (alpha <= 0) return; BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE); Graphics2D q = b.createGraphics(); q.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); q.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON); q.setFont(new Font(font, Font.PLAIN, 10).deriveFont(size)); float l = (float) q.getFontMetrics().getStringBounds(s, q).getWidth(); q.setColor(new Color(color)); q.drawString(s, cx - l / 2, cy); int[] d = ((DataBufferInt) b.getRaster().getDataBuffer()).getData();
        int a = Math.min(255, Math.round(alpha * 255)); for (int i = 0; i < d.length; i++) { int p = d[i]; if (p == 0) continue; int k = (p >>> 24) * a / 255, o = rgb[i]; int R = ((p >> 16 & 255) * a + (o >> 16 & 255) * (255 - k)) / 255, G = ((p >> 8 & 255) * a + (o >> 8 & 255) * (255 - k)) / 255, B = ((p & 255) * a + (o & 255) * (255 - k)) / 255; rgb[i] = Math.min(255, R) << 16 | Math.min(255, G) << 8 | Math.min(255, B); }
    }
}
