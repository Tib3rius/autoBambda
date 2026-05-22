import burp.api.montoya.core.Range;
import burp.api.montoya.http.message.params.HttpParameterType;
import burp.api.montoya.http.message.params.ParsedHttpParameter;

/**
 * Concrete implementation of ParsedHttpParameter for testing.
 */
public class StubParsedHttpParameter implements ParsedHttpParameter {
    private final String name;
    private final String value;
    private final HttpParameterType type;
    private final int nameStart;
    private final int nameEnd;
    private final int valueStart;
    private final int valueEnd;

    public StubParsedHttpParameter(String name, String value, HttpParameterType type,
                                    int nameStart, int nameEnd, int valueStart, int valueEnd) {
        this.name = name;
        this.value = value;
        this.type = type;
        this.nameStart = nameStart;
        this.nameEnd = nameEnd;
        this.valueStart = valueStart;
        this.valueEnd = valueEnd;
    }

    public StubParsedHttpParameter(String name, String value, HttpParameterType type) {
        this(name, value, type, 0, 0, 0, 0);
    }

    @Override public String name() { return name; }
    @Override public String value() { return value; }
    @Override public HttpParameterType type() { return type; }

    @Override
    public Range nameOffsets() {
        return Range.range(nameStart, nameEnd);
    }

    @Override
    public Range valueOffsets() {
        return Range.range(valueStart, valueEnd);
    }
}
