import burp.api.montoya.collaborator.CollaboratorServer;

public class StubCollaboratorServer implements CollaboratorServer {
    private static final String FAKE_ADDRESS = "fake-collab.burpcollaborator.net";

    @Override
    public String address() {
        return FAKE_ADDRESS;
    }

    @Override
    public boolean isLiteralAddress() {
        return false;
    }
}
