import burp.api.montoya.core.ByteArray;
import burp.api.montoya.utilities.NumberUtils;

public class StubNumberUtils implements NumberUtils {
    private long parseBinary(String s) { return Long.parseLong(s, 2); }
    private long parseBinary(ByteArray b) { return Long.parseLong(b.toString(), 2); }
    @Override public String convertBinaryToOctal(String s) { return Long.toOctalString(parseBinary(s)); }
    @Override public String convertBinaryToOctal(ByteArray b) { return Long.toOctalString(parseBinary(b)); }
    @Override public String convertBinaryToDecimal(String s) { return Long.toString(parseBinary(s)); }
    @Override public String convertBinaryToDecimal(ByteArray b) { return Long.toString(parseBinary(b)); }
    @Override public String convertBinaryToHex(String s) { return Long.toHexString(parseBinary(s)); }
    @Override public String convertBinaryToHex(ByteArray b) { return Long.toHexString(parseBinary(b)); }
    @Override public String convertOctalToBinary(String s) { return Long.toBinaryString(Long.parseLong(s, 8)); }
    @Override public String convertOctalToDecimal(String s) { return Long.toString(Long.parseLong(s, 8)); }
    @Override public String convertOctalToHex(String s) { return Long.toHexString(Long.parseLong(s, 8)); }
    @Override public String convertDecimalToBinary(String s) { return Long.toBinaryString(Long.parseLong(s)); }
    @Override public String convertDecimalToOctal(String s) { return Long.toOctalString(Long.parseLong(s)); }
    @Override public String convertDecimalToHex(String s) { return Long.toHexString(Long.parseLong(s)); }
    @Override public String convertHexToBinary(String s) { return Long.toBinaryString(Long.parseLong(s, 16)); }
    @Override public String convertHexToOctal(String s) { return Long.toOctalString(Long.parseLong(s, 16)); }
    @Override public String convertHexToDecimal(String s) { return Long.toString(Long.parseLong(s, 16)); }
    @Override public String convertBinary(String s, int r) { return Long.toString(parseBinary(s), r); }
    @Override public String convertOctal(String s, int r) { return Long.toString(Long.parseLong(s, 8), r); }
    @Override public String convertDecimal(String s, int r) { return Long.toString(Long.parseLong(s), r); }
    @Override public String convertHex(String s, int r) { return Long.toString(Long.parseLong(s, 16), r); }
}
