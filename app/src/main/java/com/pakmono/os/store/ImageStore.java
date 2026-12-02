package com.pakmono.os.store;

import android.content.Context;
import android.net.Uri;
import android.os.StatFs;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;

/** Sandbox-only import; never flashes, mounts, extracts or executes images. */
public final class ImageStore {
    public static final long MAX_IMAGE_BYTES = 6L * 1024L * 1024L * 1024L;
    public static final class Imported {
        public final File path;
        public final long bytes;
        public final String sha256;
        public Imported(File path, long bytes, String sha256) {
            this.path = path; this.bytes = bytes; this.sha256 = sha256;
        }
    }
    private ImageStore() {}
    public static Imported importFromDocument(Context context, Uri uri, String expectedSha256) throws Exception {
        if (expectedSha256 == null || !expectedSha256.matches("(?i)[a-f0-9]{64}"))
            throw new IllegalArgumentException("A trusted 64-character SHA-256 checksum is required");
        String expected = expectedSha256.toLowerCase(Locale.ROOT);
        File dir = new File(context.getFilesDir(),"rom-images");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cannot create private image directory");
        long free = new StatFs(dir.getAbsolutePath()).getAvailableBytes();
        if (free < 128L * 1024L * 1024L) throw new IllegalStateException("Insufficient free storage");
        File temp = File.createTempFile("import-", ".partial", dir);
        long count = 0;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new IllegalStateException("Document source unavailable");
                byte[] block = new byte[128 * 1024];
                int n;
                while ((n = in.read(block)) != -1) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException("Import cancelled");
                    count += n;
                    if (count > MAX_IMAGE_BYTES || count > free - 64L * 1024L * 1024L)
                        throw new IllegalStateException("Image exceeds storage budget");
                    md.update(block,0,n);
                    out.write(block,0,n);
                }
                out.getFD().sync();
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest()) hex.append(String.format(Locale.ROOT,"%02x",b & 255));
            String actual = hex.toString();
            if (!MessageDigest.isEqual(actual.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                    expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII)))
                throw new SecurityException("SHA-256 mismatch: imported data discarded");
            File target = new File(dir,actual+".img");
            if (!temp.renameTo(target)) {
                if (target.isFile() && target.length()==count) return new Imported(target,count,actual);
                throw new IllegalStateException("Cannot atomically store verified image");
            }
            return new Imported(target,count,actual);
        } finally {
            if (temp.exists()) temp.delete();
        }
    }
}
