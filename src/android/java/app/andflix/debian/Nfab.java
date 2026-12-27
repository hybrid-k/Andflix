package app.andflix.debian;

import android.content.Context;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Installs the ad blocker NFAB from its newest release on GitHub.
 * Chrome turns an outdated extension off and may take hours to update it. So each release gets a key and with it an ID of its own:
 * Chrome installs it as a new extension and removes the one before.
 */
class Nfab {
    private static final String RELEASE = "https://github.com/hybrid-k/NFAB/releases/latest/download/NFAB.zip";
    private static final int TIMEOUT = 5_000;
    private static final String MANIFEST = "manifest.json";
    private static final String FOLDER = "file:///opt/andflix/";
    private static final String UPDATE = "<?xml version='1.0' encoding='UTF-8'?>\n"
            + "<gupdate xmlns='http://www.google.com/update2/response' protocol='2.0'>"
            + "<app appid='%s'><updatecheck codebase='" + FOLDER + "nfab.crx' version='%s' /></app></gupdate>\n";

    private final File folder;
    private final File zip;
    private final File key;

    Nfab(Context context) {
        folder = new File(context.getFilesDir(), "nfab");
        zip = new File(folder, "NFAB.zip");
        key = new File(folder, "key");
    }

    /** Adds it to the files for Chrome. A newer release is only downloaded meanwhile, so that starting takes no longer. */
    void addTo(File scripts) {
        boolean isFirst = !zip.exists();
        if (isFirst) update();
        try {
            if (zip.exists()) install(scripts.toPath());
        } catch (IOException | GeneralSecurityException | JSONException e) {
            Log.w("Andflix", "NFAB was not installed", e);
        }
        if (!isFirst) new Thread(this::update).start();
    }

    private void update() {
        try (InputStream in = Download.open(RELEASE, TIMEOUT)) {
            byte[] newest = Download.read(in);
            if (zip.exists() && Arrays.equals(newest, Files.readAllBytes(zip.toPath()))) return;
            folder.mkdirs();
            Path part = new File(folder, "NFAB.part").toPath();
            Files.write(part, newest);
            Files.deleteIfExists(key.toPath());
            Files.move(part, zip.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Log.w("Andflix", "NFAB was not downloaded", e);
        }
    }

    private void install(Path scripts) throws IOException, GeneralSecurityException, JSONException {
        Crx crx = new Crx(key);
        try (ZipFile release = new ZipFile(zip)) {
            String root = root(release);
            String version = new JSONObject(text(read(release, root + MANIFEST))).getString("version");
            Files.write(scripts.resolve("nfab.crx"), crx.sign(repack(release, root)));
            Files.write(scripts.resolve("nfab.xml"), String.format(UPDATE, crx.id(), version).getBytes(StandardCharsets.UTF_8));
            allow(crx.id(), scripts.resolve("policy.json"));
        }
    }

    private static void allow(String id, Path policyFile) throws IOException, JSONException {
        JSONObject policy = new JSONObject(text(Files.readAllBytes(policyFile)));
        policy.getJSONObject("ExtensionSettings").put(id, new JSONObject()
                .put("installation_mode", "normal_installed")
                .put("override_update_url", true)
                .put("update_url", FOLDER + "nfab.xml"));
        Files.write(policyFile, policy.toString(2).getBytes(StandardCharsets.UTF_8));
    }

    /** The extension may be in a folder of its own inside the zip. */
    private static String root(ZipFile release) throws IOException {
        for (ZipEntry entry : Collections.list(release.entries())) {
            String name = entry.getName();
            if (name.equals(MANIFEST) || name.endsWith("/" + MANIFEST)) return name.substring(0, name.length() - MANIFEST.length());
        }
        throw new IOException("no " + MANIFEST);
    }

    private static byte[] repack(ZipFile release, String root) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream packed = new ZipOutputStream(out)) {
            for (ZipEntry entry : Collections.list(release.entries())) {
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith(root)) continue;
                ZipEntry copy = new ZipEntry(name.substring(root.length()));
                copy.setTime(entry.getTime());
                packed.putNextEntry(copy);
                packed.write(read(release, name));
            }
        }
        return out.toByteArray();
    }

    private static byte[] read(ZipFile release, String name) throws IOException {
        try (InputStream in = release.getInputStream(release.getEntry(name))) { return Download.read(in); }
    }

    private static String text(byte[] data) { return new String(data, StandardCharsets.UTF_8); }
}
