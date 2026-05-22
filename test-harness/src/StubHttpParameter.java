import burp.api.montoya.http.message.params.HttpParameter;
import burp.api.montoya.http.message.params.HttpParameterType;

/**
 * Simple stub implementation of HttpParameter for factory methods.
 */
public class StubHttpParameter implements HttpParameter {
    private final String name;
    private final String value;
    private final HttpParameterType type;

    public StubHttpParameter(String name, String value, HttpParameterType type) {
        this.name = name;
        this.value = value;
        this.type = type;
    }

    @Override public String name() { return name; }
    @Override public String value() { return value; }
    @Override public HttpParameterType type() { return type; }
}
