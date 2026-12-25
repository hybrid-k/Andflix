package app.andflix.debian;

import android.system.ErrnoException;
import android.system.Os;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** Unpacks a tar stream in the PAX format. Hard links become copies, because apps may not create hard links. */
class Tar {
    private static final int BLOCK = 512;

    private final DataInputStream in;
    private final File target;
    private final byte[] header = new byte[BLOCK];
    private final byte[] buffer = new byte[1 << 16];

    Tar(InputStream in, File target) {
        this.in = new DataInputStream(in);
        this.target = target;
    }

    void unpack() throws IOException {
        Map<String, String> extra = new HashMap<>();
        while (true) {
            in.readFully(header);
            if (header[0] == 0) return;
            long size = octal(124, 12);
            char type = (char) header[156];
            if (type == 'x') { extra = readExtra(size); continue; }
            String name = extra.getOrDefault("path", text(345, 155).isEmpty() ? text(0, 100) : text(345, 155) + "/" + text(0, 100));
            String link = extra.getOrDefault("linkpath", text(157, 100));
            extra = new HashMap<>();
            try {
                write(type, resolve(name), link, size);
            } catch (ErrnoException e) {
                throw new IOException(name, e);
            }
        }
    }

    private void write(char type, File file, String link, long size) throws IOException, ErrnoException {
        int mode = (int) octal(100, 8);
        switch (type) {
            case '0': case 0: copy(size, file); break;
            case '1': Files.copy(resolve(link).toPath(), file.toPath()); break;
            case '2': Os.symlink(link, file.getPath()); return;
            case '5': file.mkdirs(); mode |= 0700; break;
            default: throw new IOException("Unsupported entry " + type + ": " + file);
        }
        Os.chmod(file.getPath(), mode);
    }

    private File resolve(String name) throws IOException {
        for (String part : name.split("/")) if (part.equals("..")) throw new IOException("Unexpected path: " + name);
        return new File(target, name);
    }

    private void copy(long size, File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            for (long left = size; left > 0; ) {
                int n = in.read(buffer, 0, (int) Math.min(left, buffer.length));
                if (n < 0) throw new IOException("The image ends too early.");
                out.write(buffer, 0, n);
                left -= n;
            }
        }
        in.readFully(buffer, 0, (int) padding(size));
    }

    /** Records like "30 path=a/very/long/name\n", where the number is the length of the record. */
    private Map<String, String> readExtra(long size) throws IOException {
        byte[] data = new byte[(int) (size + padding(size))];
        in.readFully(data);
        Map<String, String> extra = new HashMap<>();
        for (int start = 0; start < size; ) {
            int space = start;
            while (data[space] != ' ') space++;
            int length = Integer.parseInt(new String(data, start, space - start, StandardCharsets.UTF_8));
            String record = new String(data, space + 1, start + length - space - 2, StandardCharsets.UTF_8);
            int equals = record.indexOf('=');
            extra.put(record.substring(0, equals), record.substring(equals + 1));
            start += length;
        }
        return extra;
    }

    private String text(int offset, int length) {
        return new String(header, offset, length, StandardCharsets.UTF_8).split("\0", 2)[0];
    }

    private long octal(int offset, int length) {
        String digits = text(offset, length).trim();
        return digits.isEmpty() ? 0 : Long.parseLong(digits, 8);
    }

    private static long padding(long size) { return (BLOCK - size % BLOCK) % BLOCK; }
}
