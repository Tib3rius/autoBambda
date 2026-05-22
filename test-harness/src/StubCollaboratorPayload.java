import burp.api.montoya.collaborator.*;
import java.util.Optional;

public class StubCollaboratorPayload implements CollaboratorPayload {
    private final String subdomain;
    private final StubInteractionId interactionId;
    private final StubCollaboratorServer server;
    private final String customData;

    public StubCollaboratorPayload(String subdomain, String customData) {
        this.subdomain = subdomain;
        this.interactionId = new StubInteractionId(subdomain);
        this.server = new StubCollaboratorServer();
        this.customData = customData;
    }

    public StubCollaboratorPayload(String subdomain) {
        this(subdomain, null);
    }

    @Override
    public InteractionId id() {
        return interactionId;
    }

    @Override
    public Optional<String> customData() {
        return Optional.ofNullable(customData);
    }

    @Override
    public Optional<CollaboratorServer> server() {
        return Optional.of(server);
    }

    @Override
    public String toString() {
        return subdomain + "." + server.address();
    }
}
