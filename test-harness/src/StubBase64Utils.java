import burp.api.montoya.core.ByteArray;
import burp.api.montoya.utilities.*;
import java.util.Arrays;
import java.util.Base64;

public class StubBase64Utils implements Base64Utils {
    private Base64.Encoder getEncoder(Base64EncodingOptions... options) {
        boolean url = Arrays.asList(options).contains(Base64EncodingOptions.URL);
        boolean noPad = Arrays.asList(options).contains(Base64EncodingOptions.NO_PADDING);
        var enc = url ? Base64.getUrlEncoder() : Base64.getEncoder();
        return noPad ? enc.withoutPadding() : enc;
    }
    private Base64.Decoder getDecoder(Base64DecodingOptions... options) {
        return Arrays.asList(options).contains(Base64DecodingOptions.URL) ? Base64.getUrlDecoder() : Base64.getDecoder();
    }
    @Override public ByteArray encode(ByteArray data, Base64EncodingOptions... o) { return ByteArray.byteArray(getEncoder(o).encode(data.getBytes())); }
    @Override public ByteArray encode(String data, Base64EncodingOptions... o) { return ByteArray.byteArray(getEncoder(o).encode(data.getBytes())); }
    @Override public String encodeToString(ByteArray data, Base64EncodingOptions... o) { return getEncoder(o).encodeToString(data.getBytes()); }
    @Override public String encodeToString(String data, Base64EncodingOptions... o) { return getEncoder(o).encodeToString(data.getBytes()); }
    @Override public ByteArray decode(ByteArray data, Base64DecodingOptions... o) { return ByteArray.byteArray(getDecoder(o).decode(data.getBytes())); }
    @Override public ByteArray decode(String data, Base64DecodingOptions... o) { return ByteArray.byteArray(getDecoder(o).decode(data)); }
}
