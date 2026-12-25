package app.andflix.debian;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

class Scripts {
    private static final String FOLDER = "linux";

    static File unpack(Context context) throws IOException {
        File folder = new File(context.getFilesDir(), FOLDER);
        folder.mkdirs();
        for (String name : context.getAssets().list(FOLDER)) {
            try (InputStream in = context.getAssets().open(FOLDER + "/" + name)) {
                Files.copy(in, new File(folder, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return folder;
    }
}
