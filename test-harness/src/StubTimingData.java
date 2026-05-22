import burp.api.montoya.http.handler.TimingData;

import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * Concrete implementation of TimingData for testing.
 */
public class StubTimingData implements TimingData {
    private final long delayMs;

    public StubTimingData(long delayMs) {
        this.delayMs = delayMs;
    }

    @Override
    public Duration timeBetweenRequestSentAndStartOfResponse() {
        return Duration.ofMillis(delayMs);
    }

    @Override
    public Duration timeBetweenRequestSentAndEndOfResponse() {
        return Duration.ofMillis(delayMs + 10);
    }

    @Override
    public ZonedDateTime timeRequestSent() {
        return ZonedDateTime.now().minusNanos(delayMs * 1_000_000);
    }
}
