import burp.api.montoya.core.Range;

/**
 * Stub implementation of Range for the test harness.
 */
public class StubRange implements Range {
    private final int start;
    private final int end;

    public StubRange(int start, int end) {
        this.start = start;
        this.end = end;
    }

    @Override public int startIndexInclusive() { return start; }
    @Override public int endIndexExclusive() { return end; }
    @Override public boolean contains(int index) { return index >= start && index < end; }

    @Override
    public String toString() {
        return "Range[" + start + ", " + end + ")";
    }
}
