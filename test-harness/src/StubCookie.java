import burp.api.montoya.http.message.Cookie;

import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * Concrete implementation of Cookie, parsed from Set-Cookie headers.
 */
public class StubCookie implements Cookie {
    private final String name;
    private final String value;
    private final String domain;
    private final String path;

    public StubCookie(String name, String value, String domain, String path) {
        this.name = name;
        this.value = value;
        this.domain = domain;
        this.path = path;
    }

    /** Parse a Set-Cookie header value like "name=value; Path=/; Domain=.example.com; Secure; HttpOnly" */
    public static StubCookie parse(String setCookieValue) {
        String[] parts = setCookieValue.split(";");
        String nameVal = parts[0].trim();
        int eq = nameVal.indexOf('=');
        String name = eq >= 0 ? nameVal.substring(0, eq).trim() : nameVal.trim();
        String value = eq >= 0 ? nameVal.substring(eq + 1).trim() : "";

        String domain = "";
        String path = "/";
        for (int i = 1; i < parts.length; i++) {
            String attr = parts[i].trim();
            String attrLower = attr.toLowerCase();
            if (attrLower.startsWith("domain=")) {
                domain = attr.substring(7).trim();
            } else if (attrLower.startsWith("path=")) {
                path = attr.substring(5).trim();
            }
        }

        return new StubCookie(name, value, domain, path);
    }

    /** Check if the raw Set-Cookie value contains a specific attribute (case-insensitive). */
    public static boolean hasAttribute(String setCookieValue, String attribute) {
        String[] parts = setCookieValue.split(";");
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].trim().toLowerCase().startsWith(attribute.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    @Override public String name() { return name; }
    @Override public String value() { return value; }
    @Override public String domain() { return domain; }
    @Override public String path() { return path; }
    @Override public Optional<ZonedDateTime> expiration() { return Optional.empty(); }
}
