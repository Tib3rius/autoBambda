import burp.api.montoya.core.ByteArray;
import burp.api.montoya.utilities.*;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class StubUrlUtils implements URLUtils {
    @Override public String encode(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    @Override public String encode(String s, URLEncoding encoding) { return encode(s); }
    @Override public String decode(String s) { return URLDecoder.decode(s, StandardCharsets.UTF_8); }
    @Override public ByteArray encode(ByteArray b) { return ByteArray.byteArray(encode(b.toString())); }
    @Override public ByteArray decode(ByteArray b) { return ByteArray.byteArray(decode(b.toString())); }
}
