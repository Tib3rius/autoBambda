import burp.api.montoya.collaborator.*;
import java.security.SecureRandom;
import java.util.*;

/**
 * Faked CollaboratorClient for testing. Generates fake payloads with
 * random subdomains and maintains an in-memory interaction queue that
 * can be populated via addInteraction() for testing.
 */
public class StubCollaboratorClient implements CollaboratorClient {
    private static final String ALPHANUM = "abcdefghijklmnopqrstuvwxyz0123456789";
    private final SecureRandom random = new SecureRandom();
    private final StubCollaboratorServer server = new StubCollaboratorServer();
    private final List<Interaction> interactions = new ArrayList<>();
    private final List<String> generatedPayloadIds = new ArrayList<>();

    @Override
    public CollaboratorPayload generatePayload(PayloadOption... options) {
        String subdomain = randomString(16);
        generatedPayloadIds.add(subdomain);
        return new StubCollaboratorPayload(subdomain);
    }

    @Override
    public CollaboratorPayload generatePayload(String customData, PayloadOption... options) {
        String subdomain = randomString(16);
        generatedPayloadIds.add(subdomain);
        return new StubCollaboratorPayload(subdomain, customData);
    }

    @Override
    public List<Interaction> getAllInteractions() {
        var result = new ArrayList<>(interactions);
        interactions.clear();
        return result;
    }

    @Override
    public List<Interaction> getInteractions(InteractionFilter filter) {
        var result = new ArrayList<Interaction>();
        var it = interactions.iterator();
        while (it.hasNext()) {
            var interaction = it.next();
            if (filter.matches(server, interaction)) {
                result.add(interaction);
                it.remove();
            }
        }
        return result;
    }

    @Override
    public CollaboratorServer server() {
        return server;
    }

    @Override
    public SecretKey getSecretKey() {
        return SecretKey.secretKey("fake-secret-key-for-testing");
    }

    /** Add a simulated interaction (for test harness use) */
    public void addInteraction(String payloadId, InteractionType type) {
        interactions.add(new StubInteraction(payloadId, type));
    }

    /** Get all generated payload IDs (for test verification) */
    public List<String> getGeneratedPayloadIds() {
        return Collections.unmodifiableList(generatedPayloadIds);
    }

    private String randomString(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHANUM.charAt(random.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }
}
