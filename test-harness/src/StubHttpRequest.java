import burp.api.montoya.core.ByteArray;
import burp.api.montoya.core.Marker;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.ContentType;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.params.*;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.requests.HttpTransformation;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Concrete implementation of HttpRequest for testing.
 */
public class StubHttpRequest implements HttpRequest {
    private final String raw;
    private final String method;
    private final String path;
    private final String httpVersion;
    private final List<HttpHeader> headers;
    private final String bodyStr;
    private final int bodyOffset;
    private final StubHttpService service;

    private StubHttpRequest(String raw, String method, String path, String httpVersion,
                            List<HttpHeader> headers, String bodyStr, int bodyOffset, StubHttpService service) {
        this.raw = raw;
        this.method = method;
        this.path = path;
        this.httpVersion = httpVersion;
        this.headers = headers;
        this.bodyStr = bodyStr;
        this.bodyOffset = bodyOffset;
        this.service = service;
    }

    /** Parse a raw HTTP request, inferring service from Host header. */
    public static StubHttpRequest parse(String rawRequest, StubHttpService service) {
        if (rawRequest == null || rawRequest.isEmpty()) return null;

        String normalized = rawRequest.replace("\r\n", "\n");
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
        String requestLine = headerLines[0];

        String[] parts = requestLine.split("\\s+", 3);
        String method = parts.length > 0 ? parts[0] : "GET";
        String path = parts.length > 1 ? parts[1] : "/";
        String version = parts.length > 2 ? parts[2] : "HTTP/1.1";

        List<HttpHeader> hdrs = new ArrayList<>();
        for (int i = 1; i < headerLines.length; i++) {
            if (!headerLines[i].isEmpty()) {
                hdrs.add(StubHttpHeader.parse(headerLines[i]));
            }
        }

        // Infer service from Host header if not provided
        if (service == null) {
            for (HttpHeader h : hdrs) {
                if (h.name().equalsIgnoreCase("Host")) {
                    String hostVal = h.value();
                    boolean secure = false; // Default; can't determine from Host alone
                    service = StubHttpService.fromUrl("http://" + hostVal);
                    break;
                }
            }
            if (service == null) {
                service = new StubHttpService("localhost", 80, false);
            }
        }

        return new StubHttpRequest(rawRequest, method, path, version, hdrs, body, bodyOff, service);
    }

    /** Rebuild the raw request from components. */
    private StubHttpRequest rebuild(String method, String path, List<HttpHeader> newHeaders, String newBody) {
        StringBuilder sb = new StringBuilder();
        sb.append(method).append(" ").append(path).append(" ").append(httpVersion).append("\r\n");
        for (HttpHeader h : newHeaders) {
            sb.append(h.name()).append(": ").append(h.value()).append("\r\n");
        }
        sb.append("\r\n").append(newBody != null ? newBody : bodyStr);
        return StubHttpRequest.parse(sb.toString(), service);
    }

    @Override public String method() { return method; }

    @Override public String url() {
        return service.toString() + path;
    }

    @Override public String path() { return path; }

    @Override public String query() {
        int q = path.indexOf('?');
        return q >= 0 ? path.substring(q + 1) : "";
    }

    @Override public String pathWithoutQuery() {
        int q = path.indexOf('?');
        return q >= 0 ? path.substring(0, q) : path;
    }

    @Override public String fileExtension() {
        String p = pathWithoutQuery();
        int dot = p.lastIndexOf('.');
        int slash = p.lastIndexOf('/');
        return (dot >= 0 && dot > slash) ? p.substring(dot + 1) : "";
    }

    @Override public HttpService httpService() { return service; }

    @Override public ContentType contentType() {
        String ct = headerValue("Content-Type");
        if (ct == null || ct.isEmpty()) return ContentType.NONE;
        String lower = ct.toLowerCase().split(";")[0].trim();
        if (lower.contains("application/json")) return ContentType.JSON;
        if (lower.contains("application/x-www-form-urlencoded")) return ContentType.URL_ENCODED;
        if (lower.contains("multipart/")) return ContentType.MULTIPART;
        if (lower.contains("xml")) return ContentType.XML;
        if (lower.contains("application/x-amf")) return ContentType.AMF;
        return ContentType.UNKNOWN;
    }

    @Override public String httpVersion() { return httpVersion; }

    @Override public List<HttpHeader> headers() { return Collections.unmodifiableList(headers); }

    @Override public HttpHeader header(String name) {
        for (HttpHeader h : headers) if (h.name().equalsIgnoreCase(name)) return h;
        return null;
    }

    @Override public String headerValue(String name) {
        HttpHeader h = header(name);
        return h != null ? h.value() : null;
    }

    @Override public boolean hasHeader(HttpHeader header) { return hasHeader(header.name(), header.value()); }

    @Override public boolean hasHeader(String name) { return header(name) != null; }

    @Override public boolean hasHeader(String name, String value) {
        for (HttpHeader h : headers) {
            if (h.name().equalsIgnoreCase(name) && h.value().equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    @Override public int bodyOffset() { return bodyOffset; }
    @Override public ByteArray body() { return new StubByteArray(bodyStr); }
    @Override public String bodyToString() { return bodyStr; }

    @Override public ByteArray toByteArray() { return new StubByteArray(raw); }
    @Override public String toString() { return raw; }

    @Override public List<Marker> markers() { return Collections.emptyList(); }

    @Override public boolean contains(String searchTerm, boolean caseSensitive) {
        String text = raw, term = searchTerm;
        if (!caseSensitive) { text = text.toLowerCase(); term = term.toLowerCase(); }
        return text.contains(term);
    }

    @Override public boolean contains(Pattern pattern) { return pattern.matcher(raw).find(); }

    @Override public boolean isInScope() { return true; }

    @Override public HttpRequest copyToTempFile() { return this; }

    // Parameters - parsed from URL query and form body
    private List<ParsedHttpParameter> parsedParams = null;

    private List<ParsedHttpParameter> parseParams() {
        if (parsedParams != null) return parsedParams;
        parsedParams = new ArrayList<>();

        // Parse URL query parameters
        String q = query();
        if (!q.isEmpty()) {
            for (String pair : q.split("&")) {
                int eq = pair.indexOf('=');
                String name = eq >= 0 ? pair.substring(0, eq) : pair;
                String value = eq >= 0 ? pair.substring(eq + 1) : "";
                parsedParams.add(new StubParsedHttpParameter(name, value, HttpParameterType.URL));
            }
        }

        // Parse body parameters if content type is form-urlencoded
        String ct = headerValue("Content-Type");
        if (ct != null && ct.toLowerCase().contains("application/x-www-form-urlencoded") && !bodyStr.isEmpty()) {
            for (String pair : bodyStr.split("&")) {
                int eq = pair.indexOf('=');
                String name = eq >= 0 ? pair.substring(0, eq) : pair;
                String value = eq >= 0 ? pair.substring(eq + 1) : "";
                parsedParams.add(new StubParsedHttpParameter(name, value, HttpParameterType.BODY));
            }
        }

        // Parse cookie parameters
        String cookieHeader = headerValue("Cookie");
        if (cookieHeader != null && !cookieHeader.isEmpty()) {
            for (String pair : cookieHeader.split(";")) {
                String trimmed = pair.trim();
                int eq = trimmed.indexOf('=');
                String name = eq >= 0 ? trimmed.substring(0, eq).trim() : trimmed;
                String value = eq >= 0 ? trimmed.substring(eq + 1).trim() : "";
                parsedParams.add(new StubParsedHttpParameter(name, value, HttpParameterType.COOKIE));
            }
        }

        return parsedParams;
    }

    @Override public List<ParsedHttpParameter> parameters() { return parseParams(); }

    @Override public List<ParsedHttpParameter> parameters(HttpParameterType type) {
        List<ParsedHttpParameter> result = new ArrayList<>();
        for (ParsedHttpParameter p : parseParams()) {
            if (p.type() == type) result.add(p);
        }
        return result;
    }

    @Override public boolean hasParameters() { return !parseParams().isEmpty(); }

    @Override public boolean hasParameters(HttpParameterType type) { return !parameters(type).isEmpty(); }

    @Override public ParsedHttpParameter parameter(String name, HttpParameterType type) {
        for (ParsedHttpParameter p : parseParams()) {
            if (p.name().equals(name) && p.type() == type) return p;
        }
        return null;
    }

    @Override public ParsedHttpParameter parameter(String name) {
        for (ParsedHttpParameter p : parseParams()) {
            if (p.name().equals(name)) return p;
        }
        return null;
    }

    @Override public String parameterValue(String name, HttpParameterType type) {
        ParsedHttpParameter p = parameter(name, type);
        return p != null ? p.value() : null;
    }

    @Override public String parameterValue(String name) {
        ParsedHttpParameter p = parameter(name);
        return p != null ? p.value() : null;
    }

    @Override public boolean hasParameter(String name, HttpParameterType type) {
        return parameter(name, type) != null;
    }

    @Override public boolean hasParameter(HttpParameter parameter) {
        return parameter(parameter.name(), parameter.type()) != null;
    }

    // Builder methods
    @Override public HttpRequest withService(HttpService service) {
        return new StubHttpRequest(raw, method, path, httpVersion, headers, bodyStr, bodyOffset,
            new StubHttpService(service.host(), service.port(), service.secure()));
    }
    @Override public HttpRequest withPath(String newPath) { return rebuild(method, newPath, headers, null); }
    @Override public HttpRequest withMethod(String newMethod) { return rebuild(newMethod, path, headers, null); }
    @Override public HttpRequest withBody(String body) { return rebuild(method, path, headers, body); }
    @Override public HttpRequest withBody(ByteArray body) { return rebuild(method, path, headers, body.toString()); }

    @Override public HttpRequest withAddedHeader(String name, String value) {
        List<HttpHeader> newHeaders = new ArrayList<>(headers);
        newHeaders.add(new StubHttpHeader(name, value));
        return rebuild(method, path, newHeaders, null);
    }
    @Override public HttpRequest withAddedHeader(HttpHeader header) { return withAddedHeader(header.name(), header.value()); }
    @Override public HttpRequest withAddedHeaders(List<? extends HttpHeader> hdrs) {
        List<HttpHeader> newHeaders = new ArrayList<>(headers);
        newHeaders.addAll(hdrs);
        return rebuild(method, path, newHeaders, null);
    }
    @Override public HttpRequest withAddedHeaders(HttpHeader... hdrs) { return withAddedHeaders(Arrays.asList(hdrs)); }

    @Override public HttpRequest withRemovedHeader(String name) {
        List<HttpHeader> newHeaders = new ArrayList<>();
        for (HttpHeader h : headers) if (!h.name().equalsIgnoreCase(name)) newHeaders.add(h);
        return rebuild(method, path, newHeaders, null);
    }
    @Override public HttpRequest withRemovedHeader(HttpHeader header) { return withRemovedHeader(header.name()); }
    @Override public HttpRequest withRemovedHeaders(List<? extends HttpHeader> hdrs) {
        HttpRequest result = this;
        for (HttpHeader h : hdrs) result = result.withRemovedHeader(h);
        return result;
    }
    @Override public HttpRequest withRemovedHeaders(HttpHeader... hdrs) { return withRemovedHeaders(Arrays.asList(hdrs)); }

    @Override public HttpRequest withUpdatedHeader(String name, String value) {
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
        return rebuild(method, path, newHeaders, null);
    }
    @Override public HttpRequest withUpdatedHeader(HttpHeader header) { return withUpdatedHeader(header.name(), header.value()); }
    @Override public HttpRequest withUpdatedHeaders(List<? extends HttpHeader> hdrs) {
        HttpRequest result = this;
        for (HttpHeader h : hdrs) result = result.withUpdatedHeader(h);
        return result;
    }
    @Override public HttpRequest withUpdatedHeaders(HttpHeader... hdrs) { return withUpdatedHeaders(Arrays.asList(hdrs)); }

    @Override public HttpRequest withHeader(HttpHeader header) { return withUpdatedHeader(header); }
    @Override public HttpRequest withHeader(String name, String value) { return withUpdatedHeader(name, value); }

    @Override public HttpRequest withMarkers(List<Marker> markers) { return this; }
    @Override public HttpRequest withMarkers(Marker... markers) { return this; }
    @Override public HttpRequest withDefaultHeaders() { return this; }

    // --- Parameter modification helpers ---

    /** Collect current params into mutable lists by type. */
    private List<List<HttpParameter>> collectParamsByType() {
        var urlParams = new ArrayList<HttpParameter>();
        var bodyParams = new ArrayList<HttpParameter>();
        var cookieParams = new ArrayList<HttpParameter>();
        for (var p : parseParams()) {
            switch (p.type()) {
                case URL: urlParams.add(HttpParameter.urlParameter(p.name(), p.value())); break;
                case BODY: bodyParams.add(HttpParameter.bodyParameter(p.name(), p.value())); break;
                case COOKIE: cookieParams.add(HttpParameter.cookieParameter(p.name(), p.value())); break;
                default: break;
            }
        }
        return List.of(urlParams, bodyParams, cookieParams);
    }

    /** Rebuild request from modified parameter lists. */
    private HttpRequest rebuildFromParams(List<HttpParameter> urlParams,
            List<HttpParameter> bodyParams, List<HttpParameter> cookieParams) {
        // Rebuild URL query string
        var newPath = pathWithoutQuery();
        if (!urlParams.isEmpty()) {
            var sb = new StringBuilder();
            for (int i = 0; i < urlParams.size(); i++) {
                if (i > 0) sb.append("&");
                sb.append(urlParams.get(i).name()).append("=").append(urlParams.get(i).value());
            }
            newPath = newPath + "?" + sb;
        }

        // Rebuild body for form-urlencoded
        String newBody = null;
        String ct = headerValue("Content-Type");
        boolean isForm = ct != null && ct.toLowerCase().contains("application/x-www-form-urlencoded");
        if (isForm) {
            var sb = new StringBuilder();
            for (int i = 0; i < bodyParams.size(); i++) {
                if (i > 0) sb.append("&");
                sb.append(bodyParams.get(i).name()).append("=").append(bodyParams.get(i).value());
            }
            newBody = sb.toString();
        }

        // Rebuild Cookie header
        var newHeaders = new ArrayList<>(headers);
        newHeaders.removeIf(h -> h.name().equalsIgnoreCase("Cookie"));
        if (!cookieParams.isEmpty()) {
            var sb = new StringBuilder();
            for (int i = 0; i < cookieParams.size(); i++) {
                if (i > 0) sb.append("; ");
                sb.append(cookieParams.get(i).name()).append("=").append(cookieParams.get(i).value());
            }
            newHeaders.add(new StubHttpHeader("Cookie", sb.toString()));
        }

        return rebuild(method, newPath, newHeaders, newBody);
    }

    @Override public HttpRequest withParameter(HttpParameter parameter) {
        return withUpdatedParameters(List.of(parameter));
    }

    @Override public HttpRequest withAddedParameters(List<? extends HttpParameter> params) {
        var byType = collectParamsByType();
        var urlParams = byType.get(0); var bodyParams = byType.get(1); var cookieParams = byType.get(2);
        for (var p : params) {
            switch (p.type()) {
                case URL: urlParams.add(p); break;
                case BODY: bodyParams.add(p); break;
                case COOKIE: cookieParams.add(p); break;
                default: break;
            }
        }
        return rebuildFromParams(urlParams, bodyParams, cookieParams);
    }
    @Override public HttpRequest withAddedParameters(HttpParameter... params) {
        return withAddedParameters(Arrays.asList(params));
    }

    @Override public HttpRequest withRemovedParameters(List<? extends HttpParameter> params) {
        var byType = collectParamsByType();
        var urlParams = byType.get(0); var bodyParams = byType.get(1); var cookieParams = byType.get(2);
        for (var p : params) {
            switch (p.type()) {
                case URL: urlParams.removeIf(e -> e.name().equals(p.name())); break;
                case BODY: bodyParams.removeIf(e -> e.name().equals(p.name())); break;
                case COOKIE: cookieParams.removeIf(e -> e.name().equals(p.name())); break;
                default: break;
            }
        }
        return rebuildFromParams(urlParams, bodyParams, cookieParams);
    }
    @Override public HttpRequest withRemovedParameters(HttpParameter... params) {
        return withRemovedParameters(Arrays.asList(params));
    }

    @Override public HttpRequest withUpdatedParameters(List<? extends HttpParameter> params) {
        var byType = collectParamsByType();
        var urlParams = byType.get(0); var bodyParams = byType.get(1); var cookieParams = byType.get(2);
        for (var p : params) {
            List<HttpParameter> target;
            switch (p.type()) {
                case URL: target = urlParams; break;
                case BODY: target = bodyParams; break;
                case COOKIE: target = cookieParams; break;
                default: continue;
            }
            boolean found = false;
            for (int i = 0; i < target.size(); i++) {
                if (target.get(i).name().equals(p.name())) {
                    target.set(i, p);
                    found = true;
                    break;
                }
            }
            if (!found) target.add(p);
        }
        return rebuildFromParams(urlParams, bodyParams, cookieParams);
    }
    @Override public HttpRequest withUpdatedParameters(HttpParameter... params) {
        return withUpdatedParameters(Arrays.asList(params));
    }
    @Override public HttpRequest withTransformationApplied(HttpTransformation transformation) { return this; }
}
