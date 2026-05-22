import burp.api.montoya.collaborator.*;
import java.net.InetAddress;
import java.time.ZonedDateTime;
import java.util.Optional;

public class StubInteraction implements Interaction {
    private final StubInteractionId id;
    private final InteractionType type;
    private final ZonedDateTime timestamp;

    public StubInteraction(String payloadId, InteractionType type) {
        this.id = new StubInteractionId(payloadId);
        this.type = type;
        this.timestamp = ZonedDateTime.now();
    }

    @Override public InteractionId id() { return id; }
    @Override public InteractionType type() { return type; }
    @Override public ZonedDateTime timeStamp() { return timestamp; }
    @Override public InetAddress clientIp() {
        try { return InetAddress.getByName("127.0.0.1"); }
        catch (Exception e) { return null; }
    }
    @Override public int clientPort() { return 12345; }
    @Override public Optional<DnsDetails> dnsDetails() { return Optional.empty(); }
    @Override public Optional<HttpDetails> httpDetails() { return Optional.empty(); }
    @Override public Optional<SmtpDetails> smtpDetails() { return Optional.empty(); }
    @Override public Optional<String> customData() { return Optional.empty(); }
}
