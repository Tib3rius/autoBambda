import burp.api.montoya.core.ByteArray;
import burp.api.montoya.utilities.*;
import java.io.*;
import java.util.zip.*;

public class StubCompressionUtils implements CompressionUtils {
    @Override public ByteArray compress(ByteArray data, CompressionType type) {
        try {
            var baos = new ByteArrayOutputStream();
            OutputStream os;
            if (type == CompressionType.GZIP) os = new GZIPOutputStream(baos);
            else if (type == CompressionType.DEFLATE) os = new DeflaterOutputStream(baos);
            else throw new UnsupportedOperationException("Compression type " + type + " not supported in test harness");
            os.write(data.getBytes()); os.close();
            return ByteArray.byteArray(baos.toByteArray());
        } catch (IOException e) { throw new RuntimeException(e); }
    }
    @Override public ByteArray decompress(ByteArray data, CompressionType type) {
        try {
            var bais = new ByteArrayInputStream(data.getBytes());
            InputStream is;
            if (type == CompressionType.GZIP) is = new GZIPInputStream(bais);
            else if (type == CompressionType.DEFLATE) is = new InflaterInputStream(bais);
            else throw new UnsupportedOperationException("Compression type " + type + " not supported in test harness");
            return ByteArray.byteArray(is.readAllBytes());
        } catch (IOException e) { throw new RuntimeException(e); }
    }
}
