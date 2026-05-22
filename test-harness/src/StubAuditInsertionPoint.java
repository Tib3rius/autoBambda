import burp.api.montoya.core.ByteArray;
import burp.api.montoya.core.Range;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.scanner.audit.insertionpoint.AuditInsertionPoint;
import burp.api.montoya.scanner.audit.insertionpoint.AuditInsertionPointType;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Stub insertion point that replaces a byte range in the base request with the payload.
 * Applies context-appropriate encoding matching Burp Suite behavior:
 *   - URL query params: URL-encoding
 *   - Form-urlencoded body: URL-encoding
 *   - JSON body: JSON string escaping
 *   - XML body: XML entity encoding
 *   - Cookie header values: URL-encoding
 *   - Other headers: CRLF stripping only
 *   - Multipart / unknown body: no encoding
 */
public class StubAuditInsertionPoint implements AuditInsertionPoint {
    private final String name;
    private final HttpRequest baseRequest;
    private final int startInclusive;
    private final int endExclusive;

    enum EncodingContext { URL, FORM_URLENCODED, JSON, XML, COOKIE, HEADER, NONE }

    public StubAuditInsertionPoint(String name, HttpRequest baseRequest, int start, int end) {
        this.name = name;
        this.baseRequest = baseRequest;
        this.startInclusive = start;
        this.endExclusive = end;
    }

    @Override
    public String name() { return name; }

    @Override
    public String baseValue() {
        String raw = baseRequest.toString();
        if (startInclusive >= 0 && endExclusive <= raw.length()) {
            return raw.substring(startInclusive, endExclusive);
        }
        return "";
    }

    private EncodingContext detectContext() {
        String raw = baseRequest.toString();
        String normalized = raw.replace("\r\n", "\n");

        int firstNewline = normalized.indexOf('\n');
        if (firstNewline < 0) firstNewline = normalized.length();

        // Adjust startInclusive for \r\n vs \n difference
        int normalizedStart = startInclusive;
        if (!raw.equals(normalized)) {
            int crCount = 0;
            for (int i = 0; i < startInclusive && i < raw.length(); i++) {
                if (raw.charAt(i) == '\r' && i + 1 < raw.length() && raw.charAt(i + 1) == '\n') {
                    crCount++;
                }
            }
            normalizedStart = startInclusive - crCount;
        }

        if (normalizedStart < firstNewline) {
            return EncodingContext.URL;
        }

        int bodyStart = normalized.indexOf("\n\n");
        if (bodyStart < 0) bodyStart = normalized.length();
        bodyStart += 2;

        if (normalizedStart < bodyStart) {
            // In headers section — check if it's a Cookie header
            String headerSection = normalized.substring(firstNewline + 1,
                Math.min(bodyStart - 2, normalized.length()));
            for (String line : headerSection.split("\n")) {
                int colonPos = line.indexOf(':');
                if (colonPos < 0) continue;
                String headerName = line.substring(0, colonPos).trim();
                // Check if our insertion point falls within this header line
                if (headerName.equalsIgnoreCase("Cookie")) {
                    int lineStart = normalized.indexOf(line, firstNewline);
                    int lineEnd = lineStart + line.length();
                    if (normalizedStart >= lineStart && normalizedStart < lineEnd) {
                        return EncodingContext.COOKIE;
                    }
                }
            }
            return EncodingContext.HEADER;
        }

        // In the body — detect Content-Type
        String ct = baseRequest.headerValue("Content-Type");
        if (ct != null) {
            ct = ct.toLowerCase();
            if (ct.contains("application/x-www-form-urlencoded")) {
                return EncodingContext.FORM_URLENCODED;
            } else if (ct.contains("application/json") || ct.contains("+json")) {
                return EncodingContext.JSON;
            } else if (ct.contains("text/xml") || ct.contains("application/xml") || ct.contains("+xml")) {
                return EncodingContext.XML;
            }
        }
        return EncodingContext.NONE;
    }

    static String encodePayload(String payload, EncodingContext context) {
        switch (context) {
            case URL:
            case FORM_URLENCODED:
            case COOKIE:
                return urlEncode(payload);
            case JSON:
                return jsonEscape(payload);
            case XML:
                return xmlEscape(payload);
            case HEADER:
                return stripCrlf(payload);
            default:
                return payload;
        }
    }

    private static String urlEncode(String payload) {
        StringBuilder sb = new StringBuilder();
        for (char c : payload.toCharArray()) {
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                || c == '-' || c == '_' || c == '.' || c == '~'
                || c == '%' || c == '@' || c == ':' || c == '/' || c == '!' || c == '*'
                || c == '\'' || c == '(' || c == ')' || c == ',' || c == ';' || c == '=') {
                sb.append(c);
            } else {
                byte[] bytes = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
                for (byte b : bytes) {
                    sb.append(String.format("%%%02X", b & 0xFF));
                }
            }
        }
        return sb.toString();
    }

    private static String jsonEscape(String payload) {
        StringBuilder sb = new StringBuilder();
        for (char c : payload.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static String xmlEscape(String payload) {
        StringBuilder sb = new StringBuilder();
        for (char c : payload.toCharArray()) {
            switch (c) {
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '&': sb.append("&amp;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String stripCrlf(String payload) {
        return payload.replace("\r", "").replace("\n", "");
    }

    @Override
    public HttpRequest buildHttpRequestWithPayload(ByteArray payload) {
        String raw = baseRequest.toString();
        String payloadStr = encodePayload(payload.toString(), detectContext());
        String modified = raw.substring(0, startInclusive) + payloadStr + raw.substring(endExclusive);
        return StubHttpRequest.parse(modified,
            new StubHttpService(baseRequest.httpService().host(),
                baseRequest.httpService().port(),
                baseRequest.httpService().secure()));
    }

    @Override
    public List<Range> issueHighlights(ByteArray payload) {
        String raw = baseRequest.toString();
        String payloadStr = encodePayload(payload.toString(), detectContext());
        int pos = raw.indexOf(payloadStr, startInclusive);
        if (pos < 0) {
            pos = startInclusive;
        }
        List<Range> ranges = new ArrayList<>();
        ranges.add(Range.range(pos, pos + payloadStr.length()));
        return ranges;
    }

    @Override
    public AuditInsertionPointType type() {
        return AuditInsertionPointType.EXTENSION_PROVIDED;
    }
}
