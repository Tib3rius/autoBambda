import burp.api.montoya.http.message.HttpHeader;

/**
 * Concrete implementation of HttpHeader for testing.
 */
public class StubHttpHeader implements HttpHeader {
    private final String name;
    private final String value;

    public StubHttpHeader(String name, String value) {
        this.name = name;
        this.value = value;
    }

    /** Parse a raw "Name: Value" header line. */
    public static StubHttpHeader parse(String line) {
        int colon = line.indexOf(':');
        if (colon < 0) return new StubHttpHeader(line.trim(), "");
        return new StubHttpHeader(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return name + ": " + value;
    }
}
