package app.andflix.debian;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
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
        try (InputStream in = new DigestInputStream(Download.open(url, TIMEOUT), sha256); OutputStream out = new FileOutputStream(file)) { Download.copy(in, out); }
        return String.format("%064x", new BigInteger(1, sha256.digest()));
    }

    private static String fetch(String url) throws IOException {
        try (InputStream in = Download.open(url, TIMEOUT)) { return new String(Download.read(in), StandardCharsets.UTF_8); }
    }

    private static String last(Pattern pattern, String text) throws IOException {
        String last = "";
        for (Matcher m = pattern.matcher(text); m.find(); ) if (m.group().compareTo(last) > 0) last = m.group();
        if (last.isEmpty()) throw new IOException("No Debian image found.");
        return last;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}
