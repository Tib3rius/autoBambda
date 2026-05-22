import burp.api.montoya.http.HttpService;

/**
 * Concrete implementation of HttpService for testing.
 */
public class StubHttpService implements HttpService {
    private final String host;
    private final int port;
    private final boolean secure;

    public StubHttpService(String host, int port, boolean secure) {
        this.host = host;
        this.port = port;
        this.secure = secure;
    }

    /** Parse from a URL like https://example.com:8443 or from a Host header. */
    public static StubHttpService fromUrl(String url) {
        boolean secure = url.startsWith("https");
        String stripped = url.replaceFirst("^https?://", "");
        stripped = stripped.split("[/?#]")[0]; // Remove path/query
        String host;
        int port;
        if (stripped.contains(":")) {
            String[] parts = stripped.split(":", 2);
            host = parts[0];
            port = Integer.parseInt(parts[1]);
        } else {
            host = stripped;
            port = secure ? 443 : 80;
        }
        return new StubHttpService(host, port, secure);
    }

    @Override
    public String host() {
        return host;
    }

    @Override
    public int port() {
        return port;
    }

    @Override
    public boolean secure() {
        return secure;
    }

    @Override
    public String ipAddress() {
        return "127.0.0.1";
    }

    @Override
    public String toString() {
        String scheme = secure ? "https" : "http";
        if ((secure && port == 443) || (!secure && port == 80)) {
            return scheme + "://" + host;
        }
        return scheme + "://" + host + ":" + port;
    }
}
