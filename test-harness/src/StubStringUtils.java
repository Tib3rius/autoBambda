import burp.api.montoya.utilities.StringUtils;

public class StubStringUtils implements StringUtils {
    @Override public String convertAsciiToHexString(String data) {
        StringBuilder sb = new StringBuilder();
        for (char c : data.toCharArray()) sb.append(String.format("%02x", (int) c));
        return sb.toString();
    }
    @Override public String convertHexStringToAscii(String hex) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hex.length() - 1; i += 2) {
            sb.append((char) Integer.parseInt(hex.substring(i, i + 2), 16));
        }
        return sb.toString();
    }
}
