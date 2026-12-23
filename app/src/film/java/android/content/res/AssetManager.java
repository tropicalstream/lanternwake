package android.content.res;
import java.io.*;
/** The app's assets, read from the project folder. Finer models made for film are preferred when they exist. */
public class AssetManager { private File find(String p) { for (String d : new String[]{ System.getProperty("film.fine", "-"), "src/main/assets" }) { File f = new File(d, p); if (f.exists()) return f; } return new File("src/main/assets", p); }
    public InputStream open(String p) throws IOException { return new FileInputStream(find(p)); }
    public AssetFileDescriptor openFd(String p) throws IOException { return new AssetFileDescriptor(find(p)); } }
