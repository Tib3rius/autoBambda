import burp.api.montoya.collaborator.InteractionId;

public class StubInteractionId implements InteractionId {
    private final String id;

    public StubInteractionId(String id) {
        this.id = id;
    }

    @Override
    public String toString() {
        return id;
    }
}
