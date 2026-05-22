import burp.api.montoya.core.ByteArray;
import burp.api.montoya.core.Range;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Concrete implementation of ByteArray for testing outside Burp.
 */
public class StubByteArray implements ByteArray {

    private byte[] data;

    public StubByteArray(byte[] data) {
        this.data = data != null ? data.clone() : new byte[0];
    }

    public StubByteArray(String text) {
        this(text != null ? text.getBytes(StandardCharsets.UTF_8) : new byte[0]);
    }

    public StubByteArray(int length) {
        this(new byte[length]);
    }

    @Override
    public byte getByte(int index) {
        return data[index];
    }

    @Override
    public void setByte(int index, int value) {
        data[index] = (byte) value;
    }

    @Override
    public void setByte(int index, byte value) {
        data[index] = value;
    }

    @Override
    public void setBytes(int index, byte... bytes) {
        System.arraycopy(bytes, 0, data, index, bytes.length);
    }

    @Override
    public void setBytes(int index, int... values) {
        for (int i = 0; i < values.length; i++) {
            data[index + i] = (byte) values[i];
        }
    }

    @Override
    public void setBytes(int index, ByteArray byteArray) {
        setBytes(index, byteArray.getBytes());
    }

    @Override
    public int length() {
        return data.length;
    }

    @Override
    public byte[] getBytes() {
        return data.clone();
    }

    @Override
    public ByteArray subArray(int startInclusive, int endExclusive) {
        return new StubByteArray(Arrays.copyOfRange(data, startInclusive, endExclusive));
    }

    @Override
    public ByteArray subArray(Range range) {
        return subArray(range.startIndexInclusive(), range.endIndexExclusive());
    }

    @Override
    public ByteArray copy() {
        return new StubByteArray(data.clone());
    }

    @Override
    public ByteArray copyToTempFile() {
        return copy();
    }

    @Override
    public int indexOf(ByteArray searchTerm) {
        return indexOf(searchTerm.toString(), false);
    }

    @Override
    public int indexOf(String searchTerm) {
        return indexOf(searchTerm, false);
    }

    @Override
    public int indexOf(ByteArray searchTerm, boolean caseSensitive) {
        return indexOf(searchTerm.toString(), caseSensitive);
    }

    @Override
    public int indexOf(String searchTerm, boolean caseSensitive) {
        return indexOf(searchTerm, caseSensitive, 0, data.length);
    }

    @Override
    public int indexOf(ByteArray searchTerm, boolean caseSensitive, int startInclusive, int endExclusive) {
        return indexOf(searchTerm.toString(), caseSensitive, startInclusive, endExclusive);
    }

    @Override
    public int indexOf(String searchTerm, boolean caseSensitive, int startInclusive, int endExclusive) {
        // Clamp bounds to data length to match Montoya API behavior
        startInclusive = Math.max(0, Math.min(startInclusive, data.length));
        endExclusive = Math.max(startInclusive, Math.min(endExclusive, data.length));
        String haystack = new String(data, startInclusive, endExclusive - startInclusive, StandardCharsets.UTF_8);
        String needle = searchTerm;
        if (!caseSensitive) {
            haystack = haystack.toLowerCase();
            needle = needle.toLowerCase();
        }
        int idx = haystack.indexOf(needle);
        return idx >= 0 ? idx + startInclusive : -1;
    }

    @Override
    public int indexOf(Pattern pattern) {
        return indexOf(pattern, 0, data.length);
    }

    @Override
    public int indexOf(Pattern pattern, int startInclusive, int endExclusive) {
        String text = new String(data, startInclusive, endExclusive - startInclusive, StandardCharsets.UTF_8);
        Matcher m = pattern.matcher(text);
        return m.find() ? m.start() + startInclusive : -1;
    }

    @Override
    public int countMatches(ByteArray searchTerm) {
        return countMatches(searchTerm.toString(), false);
    }

    @Override
    public int countMatches(String searchTerm) {
        return countMatches(searchTerm, false);
    }

    @Override
    public int countMatches(ByteArray searchTerm, boolean caseSensitive) {
        return countMatches(searchTerm.toString(), caseSensitive);
    }

    @Override
    public int countMatches(String searchTerm, boolean caseSensitive) {
        return countMatches(searchTerm, caseSensitive, 0, data.length);
    }

    @Override
    public int countMatches(ByteArray searchTerm, boolean caseSensitive, int startInclusive, int endExclusive) {
        return countMatches(searchTerm.toString(), caseSensitive, startInclusive, endExclusive);
    }

    @Override
    public int countMatches(String searchTerm, boolean caseSensitive, int startInclusive, int endExclusive) {
        String haystack = new String(data, startInclusive, endExclusive - startInclusive, StandardCharsets.UTF_8);
        String needle = searchTerm;
        if (!caseSensitive) {
            haystack = haystack.toLowerCase();
            needle = needle.toLowerCase();
        }
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    @Override
    public int countMatches(Pattern pattern) {
        return countMatches(pattern, 0, data.length);
    }

    @Override
    public int countMatches(Pattern pattern, int startInclusive, int endExclusive) {
        String text = new String(data, startInclusive, endExclusive - startInclusive, StandardCharsets.UTF_8);
        Matcher m = pattern.matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    @Override
    public ByteArray withAppended(byte... bytes) {
        byte[] newData = new byte[data.length + bytes.length];
        System.arraycopy(data, 0, newData, 0, data.length);
        System.arraycopy(bytes, 0, newData, data.length, bytes.length);
        return new StubByteArray(newData);
    }

    @Override
    public ByteArray withAppended(int... values) {
        byte[] extra = new byte[values.length];
        for (int i = 0; i < values.length; i++) extra[i] = (byte) values[i];
        return withAppended(extra);
    }

    @Override
    public ByteArray withAppended(String text) {
        return withAppended(text.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public ByteArray withAppended(ByteArray byteArray) {
        return withAppended(byteArray.getBytes());
    }

    @Override
    public String toString() {
        return new String(data, StandardCharsets.UTF_8);
    }

    @Override
    public Iterator<Byte> iterator() {
        return new Iterator<Byte>() {
            private int index = 0;
            public boolean hasNext() { return index < data.length; }
            public Byte next() { return data[index++]; }
        };
    }
}
