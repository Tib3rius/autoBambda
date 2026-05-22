import burp.api.montoya.core.Marker;
import burp.api.montoya.core.Range;

/**
 * Stub implementation of Marker for the test harness.
 */
public class StubMarker implements Marker {
    private final Range range;

    public StubMarker(Range range) {
        this.range = range;
    }

    public StubMarker(int start, int end) {
        this.range = new StubRange(start, end);
    }

    @Override public Range range() { return range; }

    @Override
    public String toString() {
        return "Marker[" + range.startIndexInclusive() + ", " + range.endIndexExclusive() + ")";
    }
}
