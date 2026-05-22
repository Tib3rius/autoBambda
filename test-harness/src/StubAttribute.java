import burp.api.montoya.http.message.responses.analysis.Attribute;
import burp.api.montoya.http.message.responses.analysis.AttributeType;

public class StubAttribute implements Attribute {
    private final AttributeType type;
    private final int value;

    public StubAttribute(AttributeType type, int value) {
        this.type = type;
        this.value = value;
    }

    @Override public AttributeType type() { return type; }
    @Override public int value() { return value; }
}
