package app.andflix.debian;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;

/** Signs extensions with a key of this device, because Chrome only installs signed ones (CRX3 files). */
class Crx {
    private final PrivateKey key;
    private final byte[] publicKey;
    private final byte[] rawId;

    Crx(File keyFile) throws IOException, GeneralSecurityException {
        if (!keyFile.exists()) Files.write(keyFile.toPath(), newKey());
        KeyFactory rsa = KeyFactory.getInstance("RSA");
        RSAPrivateCrtKey stored = (RSAPrivateCrtKey) rsa.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyFile.toPath())));
        key = stored;
        publicKey = rsa.generatePublic(new RSAPublicKeySpec(stored.getModulus(), stored.getPublicExponent())).getEncoded();
        rawId = Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(publicKey), 16);
    }

    /** Chrome derives an extension's ID from its key. */
    String id() {
        StringBuilder id = new StringBuilder();
        for (byte b : rawId) id.append((char) ('a' + (b >> 4 & 15))).append((char) ('a' + (b & 15)));
        return id.toString();
    }

    byte[] sign(byte[] zip) throws GeneralSecurityException {
        byte[] signedData = field(1, rawId);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(join("CRX3 SignedData\0".getBytes(StandardCharsets.US_ASCII), number(signedData.length), signedData, zip));
        byte[] proof = join(field(1, publicKey), field(2, signature.sign()));
        byte[] header = join(field(2, proof), field(10000, signedData));
        return join("Cr24".getBytes(StandardCharsets.US_ASCII), number(3), number(header.length), header, zip);
    }

    private static byte[] newKey() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair().getPrivate().getEncoded();
    }

    private static byte[] number(int value) { return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array(); }

    /** One length-delimited protobuf field. */
    private static byte[] field(int number, byte[] data) { return join(varint(number << 3 | 2), varint(data.length), data); }

    private static byte[] varint(int value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (; value > 127; value >>= 7) out.write(value & 127 | 128);
        out.write(value);
        return out.toByteArray();
    }

    private static byte[] join(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.write(part, 0, part.length);
        return out.toByteArray();
    }
}
