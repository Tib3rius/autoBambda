import burp.api.montoya.utilities.ByteUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StubByteUtils implements ByteUtils {
    @Override public int indexOf(byte[] data, byte[] term) { return indexOf(data, term, true, 0, data.length); }
    @Override public int indexOf(byte[] data, byte[] term, boolean cs) { return indexOf(data, term, cs, 0, data.length); }
    @Override public int indexOf(byte[] data, byte[] term, boolean cs, int from, int to) {
        String d = new String(data).substring(from, Math.min(to, data.length));
        String t = new String(term);
        int idx = cs ? d.indexOf(t) : d.toLowerCase().indexOf(t.toLowerCase());
        return idx >= 0 ? idx + from : -1;
    }
    @Override public int indexOf(byte[] data, Pattern p) { return indexOf(data, p, 0, data.length); }
    @Override public int indexOf(byte[] data, Pattern p, int from, int to) {
        Matcher m = p.matcher(new String(data).substring(from, Math.min(to, data.length)));
        return m.find() ? m.start() + from : -1;
    }
    @Override public int countMatches(byte[] data, byte[] term) { return countMatches(data, term, true, 0, data.length); }
    @Override public int countMatches(byte[] data, byte[] term, boolean cs) { return countMatches(data, term, cs, 0, data.length); }
    @Override public int countMatches(byte[] data, byte[] term, boolean cs, int from, int to) {
        String d = new String(data).substring(from, Math.min(to, data.length));
        String t = new String(term);
        if (!cs) { d = d.toLowerCase(); t = t.toLowerCase(); }
        int count = 0, idx = 0;
        while ((idx = d.indexOf(t, idx)) != -1) { count++; idx += t.length(); }
        return count;
    }
    @Override public int countMatches(byte[] data, Pattern p) { return countMatches(data, p, 0, data.length); }
    @Override public int countMatches(byte[] data, Pattern p, int from, int to) {
        Matcher m = p.matcher(new String(data).substring(from, Math.min(to, data.length)));
        int count = 0;
        while (m.find()) count++;
        return count;
    }
    @Override public String convertToString(byte[] bytes) { return new String(bytes); }
    @Override public byte[] convertFromString(String s) { return s.getBytes(); }
}
