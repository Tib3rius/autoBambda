import burp.api.montoya.core.ByteArray;
import burp.api.montoya.utilities.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class StubCryptoUtils implements CryptoUtils {
    @Override public ByteArray generateDigest(ByteArray data, DigestAlgorithm algorithm) {
        String alg;
        switch (algorithm) {
            case MD5: alg = "MD5"; break;
            case SHA_1: alg = "SHA-1"; break;
            case SHA_256: alg = "SHA-256"; break;
            case SHA_384: alg = "SHA-384"; break;
            case SHA_512: alg = "SHA-512"; break;
            case SHA3_256: alg = "SHA3-256"; break;
            case SHA3_512: alg = "SHA3-512"; break;
            default: throw new UnsupportedOperationException("Digest algorithm " + algorithm + " not supported in test harness");
        }
        try {
            return ByteArray.byteArray(MessageDigest.getInstance(alg).digest(data.getBytes()));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
