import burp.api.montoya.collaborator.*;

public class StubCollaborator implements Collaborator {
    private final StubCollaboratorClient client = new StubCollaboratorClient();

    @Override
    public CollaboratorClient createClient() {
        return client;
    }

    @Override
    public CollaboratorClient restoreClient(SecretKey secretKey) {
        return client;
    }

    @Override
    public CollaboratorPayloadGenerator defaultPayloadGenerator() {
        return client;
    }

    /** Get the underlying client for test harness interaction injection */
    public StubCollaboratorClient getClient() {
        return client;
    }
}
