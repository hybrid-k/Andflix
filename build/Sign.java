import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.List;

public class Sign {
    private static final String ALIAS = "release";

    public static void main(String[] args) throws Exception {
        File input = new File(args[0]);
        File output = new File(args[1]);
        char[] password = Files.readString(Path.of(args[3])).trim().toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileInputStream(args[2])) { store.load(in, password); }

        PrivateKey key = (PrivateKey) store.getKey(ALIAS, password);
        X509Certificate certificate = (X509Certificate) store.getCertificate(ALIAS);
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder(ALIAS, key, List.of(certificate)).build();
        new ApkSigner.Builder(List.of(signer)).setInputApk(input).setOutputApk(output).setMinSdkVersion(26)
                .setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true).build().sign();

        ApkVerifier.Result result = new ApkVerifier.Builder(output).build().verify();
        if (!result.isVerified()) throw new IllegalStateException("signature check failed: " + result.getErrors());
    }
}
