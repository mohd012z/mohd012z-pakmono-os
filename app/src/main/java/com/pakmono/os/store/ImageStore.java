package com.pakmono.os.store;

import android.content.Context;
import android.net.Uri;
import android.os.StatFs;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Bounded app-private, checksum-verified storage. Never flashes or executes images. */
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

    /** The trusted checksum must come from an independently verified release source. */
    public static Imported importFromDocument(Context context, Uri uri, String expectedSha256) throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Document source unavailable");
            return storeVerified(context, in, expectedSha256);
        }
    }

    /** Consumes and closes the input stream whether the operation succeeds or fails. */
    public static Imported storeVerified(Context context, InputStream in, String expectedSha256) throws Exception {
        try {
            return storeVerifiedOpen(context, in, expectedSha256);
        } finally {
            // Closing twice is safe for stream types used here; covers early validation failures.
            try { in.close(); } catch (IOException ignored) { }
        }
    }

    private static Imported storeVerifiedOpen(Context context, InputStream in, String expectedSha256) throws Exception {
        if (expectedSha256 == null || !expectedSha256.matches("(?i)[a-f0-9]{64}"))
            throw new IllegalArgumentException("Trusted 64-character SHA-256 is required");
        String expected = expectedSha256.toLowerCase(Locale.ROOT);
        File dir = new File(context.getFilesDir(), "rom-images");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cannot create private image directory");
        long free = new StatFs(dir.getAbsolutePath()).getAvailableBytes();
        if (free < 128L * 1024L * 1024L) throw new IllegalStateException("Insufficient free storage");
        File temp = File.createTempFile("import-", ".partial", dir);
        long count = 0;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream source = in; FileOutputStream out = new FileOutputStream(temp)) {
                byte[] block = new byte[128 * 1024];
                int n;
                while ((n = source.read(block)) != -1) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException("Import cancelled");
                    count += n;
                    if (count > MAX_IMAGE_BYTES || count > free - 64L * 1024L * 1024L)
                        throw new IllegalStateException("Image exceeds storage budget");
                    md.update(block, 0, n);
                    out.write(block, 0, n);
                }
                out.getFD().sync();
            }
            if (count == 0) throw new IllegalStateException("Empty image rejected");
            StringBuilder hex = new StringBuilder(64);
            for (byte b : md.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
            String actual = hex.toString();
            if (!MessageDigest.isEqual(actual.getBytes(StandardCharsets.US_ASCII),
                    expected.getBytes(StandardCharsets.US_ASCII)))
                throw new SecurityException("SHA-256 mismatch: data discarded");
            // .asset denotes an unclassified, verified byte stream, NOT a bootable disk.
            File target = new File(dir, actual + ".asset");
            if (!temp.renameTo(target))
                throw new IllegalStateException("Cannot atomically store verified asset");
            return new Imported(target, count, actual);
        } finally {
            if (temp.exists()) temp.delete();
        }
    }
}
