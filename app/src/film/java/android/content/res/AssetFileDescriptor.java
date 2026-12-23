package android.content.res;
import java.io.*;
public class AssetFileDescriptor implements Closeable { private final File f; AssetFileDescriptor(File f) throws IOException { if (!f.exists()) throw new FileNotFoundException(f.getPath()); this.f = f; }
    public FileInputStream createInputStream() throws IOException { return new FileInputStream(f); } public long getStartOffset() { return 0; } public long getDeclaredLength() { return f.length(); } public void close() {} }
