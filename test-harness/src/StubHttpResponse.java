import burp.api.montoya.core.ByteArray;
import burp.api.montoya.core.Marker;
import burp.api.montoya.http.message.Cookie;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.MimeType;
import burp.api.montoya.http.message.StatusCodeClass;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.http.message.responses.analysis.Attribute;
import burp.api.montoya.http.message.responses.analysis.AttributeType;
import burp.api.montoya.http.message.responses.analysis.KeywordCount;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Concrete implementation of HttpResponse for testing.
 * Parses raw HTTP response text into a usable object.
 */
public class StubHttpResponse implements HttpResponse {
    private final String raw;
    private final short statusCode;
    private final String reasonPhrase;
    private final String httpVersion;
    private final List<HttpHeader> headers;
    private final String bodyStr;
    private final int bodyOffset;

    private StubHttpResponse(String raw, short statusCode, String reasonPhrase, String httpVersion,
                             List<HttpHeader> headers, String bodyStr, int bodyOffset) {
        this.raw = raw;
        this.statusCode = statusCode;
        this.reasonPhrase = reasonPhrase;
        this.httpVersion = httpVersion;
        this.headers = headers;
        this.bodyStr = bodyStr;
        this.bodyOffset = bodyOffset;
    }

    /** Parse a raw HTTP response string. */
    public static StubHttpResponse parse(String rawResponse) {
        if (rawResponse == null || rawResponse.isEmpty()) return null;

        // Normalize line endings
        String normalized = rawResponse.replace("\r\n", "\n");

        int headerEnd = normalized.indexOf("\n\n");
        String headerSection;
        String body;
        int bodyOff;
        if (headerEnd >= 0) {
            headerSection = normalized.substring(0, headerEnd);
            body = normalized.substring(headerEnd + 2);
            bodyOff = headerEnd + 2;
        } else {
            headerSection = normalized;
            body = "";
            bodyOff = normalized.length();
        }

        String[] headerLines = headerSection.split("\n");
        String statusLine = headerLines[0];

        // Parse status line: "HTTP/1.1 200 OK"
        String[] statusParts = statusLine.split("\\s+", 3);
        String version = statusParts.length > 0 ? statusParts[0] : "HTTP/1.1";
        short code = statusParts.length > 1 ? Short.parseShort(statusParts[1]) : 0;
        String reason = statusParts.length > 2 ? statusParts[2] : "";

        List<HttpHeader> hdrs = new ArrayList<>();
        for (int i = 1; i < headerLines.length; i++) {
            if (!headerLines[i].isEmpty()) {
                hdrs.add(StubHttpHeader.parse(headerLines[i]));
            }
        }

        return new StubHttpResponse(rawResponse, code, reason, version, hdrs, body, bodyOff);
    }

    /** Build a response with modified headers (used by with* methods). */
    private StubHttpResponse rebuild(List<HttpHeader> newHeaders, String newBody) {
        StringBuilder sb = new StringBuilder();
        sb.append(httpVersion).append(" ").append(statusCode).append(" ").append(reasonPhrase).append("\r\n");
        for (HttpHeader h : newHeaders) {
            sb.append(h.name()).append(": ").append(h.value()).append("\r\n");
        }
        sb.append("\r\n").append(newBody != null ? newBody : bodyStr);
        return StubHttpResponse.parse(sb.toString());
    }

    @Override
    public short statusCode() { return statusCode; }

    @Override
    public String reasonPhrase() { return reasonPhrase; }

    @Override
    public boolean isStatusCodeClass(StatusCodeClass statusCodeClass) {
        return statusCodeClass.contains(statusCode);
    }

    @Override
    public List<Cookie> cookies() {
        List<Cookie> result = new ArrayList<>();
        for (HttpHeader h : headers) {
            if (h.name().equalsIgnoreCase("Set-Cookie")) {
                result.add(StubCookie.parse(h.value()));
            }
        }
        return result;
    }

    @Override
    public Cookie cookie(String name) {
        for (Cookie c : cookies()) {
            if (c.name().equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    @Override
    public String cookieValue(String name) {
        Cookie c = cookie(name);
        return c != null ? c.value() : null;
    }

    @Override
    public boolean hasCookie(String name) {
        return cookie(name) != null;
    }

    @Override
    public boolean hasCookie(Cookie cookie) {
        for (Cookie c : cookies()) {
            if (c.name().equalsIgnoreCase(cookie.name())) return true;
        }
        return false;
    }

    @Override
    public MimeType mimeType() { return statedMimeType(); }

    @Override
    public MimeType statedMimeType() {
        var ct = headerValue("Content-Type");
        if (ct == null || ct.isEmpty()) return MimeType.NONE;
        var lower = ct.toLowerCase().split(";")[0].trim();
        if (lower.contains("text/html")) return MimeType.HTML;
        if (lower.contains("text/plain")) return MimeType.PLAIN_TEXT;
        if (lower.contains("text/css")) return MimeType.CSS;
        if (lower.contains("javascript")) return MimeType.SCRIPT;
        if (lower.contains("json")) return MimeType.JSON;
        if (lower.contains("yaml") || lower.contains("x-yaml")) return MimeType.YAML;
        if (lower.contains("xml")) return MimeType.XML;
        if (lower.contains("text/event-stream")) return MimeType.SSE;
        if (lower.contains("image/jpeg") || lower.contains("image/jpg")) return MimeType.IMAGE_JPEG;
        if (lower.contains("image/png")) return MimeType.IMAGE_PNG;
        if (lower.contains("image/gif")) return MimeType.IMAGE_GIF;
        if (lower.contains("image/svg")) return MimeType.IMAGE_SVG_XML;
        if (lower.contains("image/bmp")) return MimeType.IMAGE_BMP;
        if (lower.contains("image/tiff")) return MimeType.IMAGE_TIFF;
        if (lower.contains("image/")) return MimeType.IMAGE_UNKNOWN;
        if (lower.contains("font/woff2")) return MimeType.FONT_WOFF2;
        if (lower.contains("font/woff")) return MimeType.FONT_WOFF;
        if (lower.contains("application/octet-stream")) return MimeType.APPLICATION_UNKNOWN;
        if (lower.contains("application/x-shockwave-flash")) return MimeType.APPLICATION_FLASH;
        if (lower.contains("rtf")) return MimeType.RTF;
        if (lower.contains("audio/") || lower.contains("sound/")) return MimeType.SOUND;
        if (lower.contains("video/")) return MimeType.VIDEO;
        return MimeType.UNRECOGNIZED;
    }

    @Override
    public MimeType inferredMimeType() { return MimeType.UNRECOGNIZED; }

    @Override
    public List<KeywordCount> keywordCounts(String... keywords) {
        List<KeywordCount> results = new ArrayList<>();
        String bodyLower = bodyStr.toLowerCase();
        for (String keyword : keywords) {
            int count = 0;
            String kw = keyword.toLowerCase();
            int idx = 0;
            while ((idx = bodyLower.indexOf(kw, idx)) >= 0) {
                count++;
                idx += kw.length();
            }
            results.add(new StubKeywordCount(keyword, count));
        }
        return results;
    }

    @Override
    public List<Attribute> attributes(AttributeType... types) {
        List<Attribute> results = new ArrayList<>();
        for (AttributeType type : types) {
            int val = computeAttribute(type);
            results.add(new StubAttribute(type, val));
        }
        return results;
    }

    private int computeAttribute(AttributeType type) {
        if (type == AttributeType.STATUS_CODE) return statusCode;
        if (type == AttributeType.CONTENT_LENGTH) return bodyStr.length();
        if (type == AttributeType.LINE_COUNT) return bodyStr.split("\n", -1).length;
        if (type == AttributeType.WORD_COUNT) return bodyStr.trim().isEmpty() ? 0 : bodyStr.trim().split("\\s+").length;
        if (type == AttributeType.HEADER_NAMES) {
            StringBuilder sb = new StringBuilder();
            for (HttpHeader h : headers) sb.append(h.name().toLowerCase()).append(",");
            return sb.toString().hashCode();
        }
        if (type == AttributeType.CONTENT_TYPE) {
            String ct = headerValue("Content-Type");
            return ct != null ? ct.hashCode() : 0;
        }
        if (type == AttributeType.BODY_CONTENT) return bodyStr.hashCode();
        if (type == AttributeType.ETAG_HEADER) {
            String etag = headerValue("ETag");
            return etag != null ? etag.hashCode() : 0;
        }
        if (type == AttributeType.PAGE_TITLE) {
            // Extract <title>...</title>
            int start = bodyStr.toLowerCase().indexOf("<title>");
            int end = bodyStr.toLowerCase().indexOf("</title>");
            if (start >= 0 && end > start) return bodyStr.substring(start + 7, end).hashCode();
            return 0;
        }
        if (type == AttributeType.LOCATION) {
            String loc = headerValue("Location");
            return loc != null ? loc.hashCode() : 0;
        }
        // Default: hash of the body for unknown attribute types
        return bodyStr.hashCode();
    }

    @Override
    public List<HttpHeader> headers() { return Collections.unmodifiableList(headers); }

    @Override
    public HttpHeader header(String name) {
        for (HttpHeader h : headers) {
            if (h.name().equalsIgnoreCase(name)) return h;
        }
        return null;
    }

    @Override
    public String headerValue(String name) {
        HttpHeader h = header(name);
        return h != null ? h.value() : null;
    }

    @Override
    public boolean hasHeader(HttpHeader header) {
        return hasHeader(header.name(), header.value());
    }

    @Override
    public boolean hasHeader(String name) {
        return header(name) != null;
    }

    @Override
    public boolean hasHeader(String name, String value) {
        for (HttpHeader h : headers) {
            if (h.name().equalsIgnoreCase(name) && h.value().equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    @Override
    public String httpVersion() { return httpVersion; }

    @Override
    public int bodyOffset() { return bodyOffset; }

    @Override
    public ByteArray body() { return new StubByteArray(bodyStr); }

    @Override
    public String bodyToString() { return bodyStr; }

    @Override
    public boolean contains(String searchTerm, boolean caseSensitive) {
        String text = raw;
        String term = searchTerm;
        if (!caseSensitive) {
            text = text.toLowerCase();
            term = term.toLowerCase();
        }
        return text.contains(term);
    }

    @Override
    public boolean contains(Pattern pattern) {
        return pattern.matcher(raw).find();
    }

    @Override
    public ByteArray toByteArray() { return new StubByteArray(raw); }

    @Override
    public String toString() { return raw; }

    @Override
    public List<Marker> markers() { return Collections.emptyList(); }

    @Override
    public HttpResponse withMarkers(List<Marker> markers) { return this; }

    @Override
    public HttpResponse withMarkers(Marker... markers) { return this; }

    @Override
    public HttpResponse withStatusCode(short statusCode) {
        return new StubHttpResponse(raw, statusCode, reasonPhrase, httpVersion, headers, bodyStr, bodyOffset);
    }

    @Override
    public HttpResponse withReasonPhrase(String reasonPhrase) {
        return new StubHttpResponse(raw, statusCode, reasonPhrase, httpVersion, headers, bodyStr, bodyOffset);
    }

    @Override
    public HttpResponse withHttpVersion(String version) {
        return new StubHttpResponse(raw, statusCode, reasonPhrase, version, headers, bodyStr, bodyOffset);
    }

    @Override
    public HttpResponse withBody(String body) { return rebuild(headers, body); }

    @Override
    public HttpResponse withBody(ByteArray body) { return rebuild(headers, body.toString()); }

    @Override
    public HttpResponse withAddedHeader(HttpHeader header) {
        List<HttpHeader> newHeaders = new ArrayList<>(headers);
        newHeaders.add(header);
        return rebuild(newHeaders, null);
    }

    @Override
    public HttpResponse withAddedHeader(String name, String value) {
        return withAddedHeader(new StubHttpHeader(name, value));
    }

    @Override
    public HttpResponse withAddedHeaders(List<? extends HttpHeader> hdrs) {
        List<HttpHeader> newHeaders = new ArrayList<>(headers);
        newHeaders.addAll(hdrs);
        return rebuild(newHeaders, null);
    }

    @Override
    public HttpResponse withAddedHeaders(HttpHeader... hdrs) {
        return withAddedHeaders(Arrays.asList(hdrs));
    }

    @Override
    public HttpResponse withUpdatedHeader(HttpHeader header) {
        return withUpdatedHeader(header.name(), header.value());
    }

    @Override
    public HttpResponse withUpdatedHeader(String name, String value) {
        List<HttpHeader> newHeaders = new ArrayList<>();
        boolean found = false;
        for (HttpHeader h : headers) {
            if (h.name().equalsIgnoreCase(name) && !found) {
                newHeaders.add(new StubHttpHeader(name, value));
                found = true;
            } else {
                newHeaders.add(h);
            }
        }
        if (!found) newHeaders.add(new StubHttpHeader(name, value));
        return rebuild(newHeaders, null);
    }

    @Override
    public HttpResponse withUpdatedHeaders(List<? extends HttpHeader> hdrs) {
        HttpResponse result = this;
        for (HttpHeader h : hdrs) result = result.withUpdatedHeader(h);
        return result;
    }

    @Override
    public HttpResponse withUpdatedHeaders(HttpHeader... hdrs) {
        return withUpdatedHeaders(Arrays.asList(hdrs));
    }

    @Override
    public HttpResponse withRemovedHeader(HttpHeader header) {
        return withRemovedHeader(header.name());
    }

    @Override
    public HttpResponse withRemovedHeader(String name) {
        List<HttpHeader> newHeaders = new ArrayList<>();
        for (HttpHeader h : headers) {
            if (!h.name().equalsIgnoreCase(name)) newHeaders.add(h);
        }
        return rebuild(newHeaders, null);
    }

    @Override
    public HttpResponse withRemovedHeaders(List<? extends HttpHeader> hdrs) {
        HttpResponse result = this;
        for (HttpHeader h : hdrs) result = result.withRemovedHeader(h);
        return result;
    }

    @Override
    public HttpResponse withRemovedHeaders(HttpHeader... hdrs) {
        return withRemovedHeaders(Arrays.asList(hdrs));
    }

    @Override
    public HttpResponse copyToTempFile() { return this; }

    // Static factory methods (match the interface signatures)
    public static HttpResponse httpResponse() { return parse("HTTP/1.1 200 OK\r\n\r\n"); }
    public static HttpResponse httpResponse(ByteArray bytes) { return parse(bytes.toString()); }
    public static HttpResponse httpResponse(String raw) { return parse(raw); }
}
