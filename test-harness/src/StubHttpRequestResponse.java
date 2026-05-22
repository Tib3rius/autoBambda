import burp.api.montoya.core.Annotations;
import burp.api.montoya.core.Marker;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.ContentType;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.http.handler.TimingData;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Concrete implementation of HttpRequestResponse for testing.
 */
public class StubHttpRequestResponse implements HttpRequestResponse {
    private final HttpRequest request;
    private final HttpResponse response;
    private final TimingData timing;

    public StubHttpRequestResponse(HttpRequest request, HttpResponse response) {
        this(request, response, null);
    }

    public StubHttpRequestResponse(HttpRequest request, HttpResponse response, TimingData timing) {
        this.request = request;
        this.response = response;
        this.timing = timing;
    }

    @Override public HttpRequest request() { return request; }
    @Override public HttpResponse response() { return response; }
    @Override public HttpService httpService() { return request != null ? request.httpService() : null; }
    @Override public boolean hasResponse() { return response != null; }

    @Override public Annotations annotations() { return null; }
    @Override public Optional<TimingData> timingData() {
        return timing != null ? Optional.of(timing) : Optional.empty();
    }

    @Override public String url() { return request != null ? request.url() : ""; }
    @Override public ContentType contentType() { return request != null ? request.contentType() : ContentType.NONE; }
    @Override public short statusCode() { return response != null ? response.statusCode() : -1; }

    @Override public List<Marker> requestMarkers() { return Collections.emptyList(); }
    @Override public List<Marker> responseMarkers() { return Collections.emptyList(); }

    @Override public boolean contains(String searchTerm, boolean caseSensitive) {
        boolean inReq = request != null && request.contains(searchTerm, caseSensitive);
        boolean inResp = response != null && response.contains(searchTerm, caseSensitive);
        return inReq || inResp;
    }

    @Override public boolean contains(Pattern pattern) {
        boolean inReq = request != null && request.contains(pattern);
        boolean inResp = response != null && response.contains(pattern);
        return inReq || inResp;
    }

    @Override public HttpRequestResponse withAnnotations(Annotations annotations) { return this; }
    @Override public HttpRequestResponse withRequestMarkers(List<Marker> markers) { return this; }
    @Override public HttpRequestResponse withRequestMarkers(Marker... markers) { return this; }
    @Override public HttpRequestResponse withResponseMarkers(List<Marker> markers) { return this; }
    @Override public HttpRequestResponse withResponseMarkers(Marker... markers) { return this; }
    @Override public HttpRequestResponse copyToTempFile() { return this; }
}
