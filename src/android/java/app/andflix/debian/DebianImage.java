package app.andflix.debian;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.tukaani.xz.XZInputStream;

/** Downloads the newest official Debian 13 image, checks its SHA-256 and unpacks it. */
class DebianImage {
    private static final String SERVER = "https://images.linuxcontainers.org/images/debian/trixie/arm64/default/";
    private static final String NAME = "rootfs.tar.xz";
    private static final Pattern BUILD = Pattern.compile("20\\d{6}_\\d{2}(?::|%3A)\\d{2}");
    private static final Pattern CHECKSUM = Pattern.compile("([0-9a-f]{64})\\s+\\*?rootfs\\.tar\\.xz");
    private static final long FREE_BYTES = 2_500_000_000L;
    private static final int TIMEOUT = 20_000;

    private final File file;
    private final File folder;

    DebianImage(Context context) {
        file = new File(context.getFilesDir(), NAME);
        folder = new File(context.getFilesDir(), "debian.new");
    }

    void prepare(Consumer<String> report) throws IOException {
        report.accept("Downloading Debian…");
        download();
        report.accept("Unpacking Debian…");
        unpack();
        file.delete();
    }

    private void download() throws IOException {
        if (file.getParentFile().getUsableSpace() < FREE_BYTES) throw new IOException("2.5 GB of free space is needed.");
        String folder = SERVER + last(BUILD, fetch(SERVER)) + "/";
        Matcher checksum = CHECKSUM.matcher(fetch(folder + "SHA256SUMS"));
        if (!checksum.find()) throw new IOException("The Debian server sent no checksum.");
        if (!save(folder + NAME).equals(checksum.group(1))) throw new IOException("The Debian download is damaged. Try again.");
    }

    private void unpack() throws IOException {
        delete(folder.toPath());
        folder.mkdirs();
        try (InputStream in = new XZInputStream(new FileInputStream(file))) { new Tar(in, folder).unpack(); }
    }

    private static void delete(Path folder) throws IOException {
        if (!Files.exists(folder)) return;
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path path : (Iterable<Path>) files.sorted(Comparator.reverseOrder())::iterator) Files.delete(path);
        }
    }

    private String save(String url) throws IOException {
        MessageDigest sha256 = sha256();
        try (InputStream in = new DigestInputStream(open(url), sha256); OutputStream out = new FileOutputStream(file)) { copy(in, out); }
        return String.format("%064x", new BigInteger(1, sha256.digest()));
    }

    private static String fetch(String url) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = open(url)) { copy(in, out); }
        return out.toString("UTF-8");
    }

    private static InputStream open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        return connection.getInputStream();
    }

    private static String last(Pattern pattern, String text) throws IOException {
        String last = "";
        for (Matcher m = pattern.matcher(text); m.find(); ) if (m.group().compareTo(last) > 0) last = m.group();
        if (last.isEmpty()) throw new IOException("No Debian image found.");
        return last;
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[1 << 16];
        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}
