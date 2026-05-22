import burp.api.montoya.internal.MontoyaObjectFactory;
import burp.api.montoya.core.*;
import burp.api.montoya.http.*;
import burp.api.montoya.http.handler.*;
import burp.api.montoya.http.message.*;
import burp.api.montoya.http.message.params.*;
import burp.api.montoya.http.message.requests.*;
import burp.api.montoya.http.message.responses.*;
import burp.api.montoya.http.sessions.*;
import burp.api.montoya.scanner.*;
import burp.api.montoya.scanner.audit.insertionpoint.*;
import burp.api.montoya.scanner.audit.issues.*;
import burp.api.montoya.collaborator.*;
import burp.api.montoya.intruder.*;
import burp.api.montoya.persistence.*;
import burp.api.montoya.proxy.*;
import burp.api.montoya.proxy.http.*;
import burp.api.montoya.proxy.websocket.*;
import burp.api.montoya.sitemap.*;
import burp.api.montoya.ui.*;
import burp.api.montoya.ui.menu.*;
import burp.api.montoya.ui.settings.*;
import burp.api.montoya.websocket.*;
import burp.api.montoya.ai.chat.*;
import burp.api.montoya.utilities.json.*;
import burp.api.montoya.utilities.shell.*;

import java.util.*;

/**
 * Implements MontoyaObjectFactory to enable static factory methods
 * (AuditResult.auditResult(), AuditIssue.auditIssue(), ByteArray.byteArray(), etc.)
 * to work outside of Burp Suite's runtime.
 *
 * Only the methods relevant to Bambda scan checks are fully implemented.
 * Others throw UnsupportedOperationException.
 */
public class StubObjectFactory implements MontoyaObjectFactory {

    // ===== AuditResult =====
    @Override
    public AuditResult auditResult(List<AuditIssue> issues) {
        return new StubAuditResult(issues);
    }

    @Override
    public AuditResult auditResult(AuditIssue... issues) {
        return new StubAuditResult(Arrays.asList(issues));
    }

    // ===== AuditIssue =====
    @Override
    public AuditIssue auditIssue(String name, String detail, String remediation, String baseUrl,
                                  AuditIssueSeverity severity, AuditIssueConfidence confidence,
                                  String background, String remediationBackground,
                                  AuditIssueSeverity typicalSeverity, List<HttpRequestResponse> requestResponses) {
        return new StubAuditIssue(name, detail, remediation, baseUrl, severity, confidence,
            background, remediationBackground, typicalSeverity, requestResponses);
    }

    @Override
    public AuditIssue auditIssue(String name, String detail, String remediation, String baseUrl,
                                  AuditIssueSeverity severity, AuditIssueConfidence confidence,
                                  String background, String remediationBackground,
                                  AuditIssueSeverity typicalSeverity, HttpRequestResponse... requestResponses) {
        return auditIssue(name, detail, remediation, baseUrl, severity, confidence,
            background, remediationBackground, typicalSeverity, Arrays.asList(requestResponses));
    }

    // ===== ByteArray =====
    @Override public ByteArray byteArrayOfLength(int length) { return new StubByteArray(length); }
    @Override public ByteArray byteArray(byte[] data) { return new StubByteArray(data); }
    @Override public ByteArray byteArray(int[] data) {
        byte[] bytes = new byte[data.length];
        for (int i = 0; i < data.length; i++) bytes[i] = (byte) data[i];
        return new StubByteArray(bytes);
    }
    @Override public ByteArray byteArray(String text) { return new StubByteArray(text); }

    // ===== HttpHeader =====
    @Override public HttpHeader httpHeader(String name, String value) { return new StubHttpHeader(name, value); }
    @Override public HttpHeader httpHeader(String line) { return StubHttpHeader.parse(line); }
    @Override public HttpHeader httpHeader(byte[] name, byte[] value) {
        return new StubHttpHeader(new String(name), new String(value));
    }

    // ===== HttpService =====
    @Override public HttpService httpService(String baseUrl) { return StubHttpService.fromUrl(baseUrl); }
    @Override public HttpService httpService(String host, boolean secure) {
        return new StubHttpService(host, secure ? 443 : 80, secure);
    }
    @Override public HttpService httpService(String host, int port, boolean secure) {
        return new StubHttpService(host, port, secure);
    }

    // ===== HttpRequest =====
    @Override public HttpRequest httpRequest() { return StubHttpRequest.parse("GET / HTTP/1.1\r\nHost: localhost\r\n\r\n", null); }
    @Override public HttpRequest httpRequest(ByteArray request) { return StubHttpRequest.parse(request.toString(), null); }
    @Override public HttpRequest httpRequest(String request) { return StubHttpRequest.parse(request, null); }
    @Override public HttpRequest httpRequest(HttpService service, ByteArray request) {
        return StubHttpRequest.parse(request.toString(), new StubHttpService(service.host(), service.port(), service.secure()));
    }
    @Override public HttpRequest httpRequest(HttpService service, String request) {
        return StubHttpRequest.parse(request, new StubHttpService(service.host(), service.port(), service.secure()));
    }
    @Override public HttpRequest httpRequestFromUrl(String url) {
        StubHttpService svc = StubHttpService.fromUrl(url);
        return StubHttpRequest.parse("GET " + url + " HTTP/1.1\r\nHost: " + svc.host() + "\r\n\r\n", svc);
    }
    @Override public HttpRequest http2Request(HttpService service, List<HttpHeader> headers, String body) {
        return httpRequest(); // Simplified
    }
    @Override public HttpRequest http2Request(HttpService service, List<HttpHeader> headers, ByteArray body) {
        return httpRequest(); // Simplified
    }

    // ===== HttpResponse =====
    @Override public HttpResponse httpResponse() { return StubHttpResponse.parse("HTTP/1.1 200 OK\r\n\r\n"); }
    @Override public HttpResponse httpResponse(String raw) { return StubHttpResponse.parse(raw); }
    @Override public HttpResponse httpResponse(ByteArray bytes) { return StubHttpResponse.parse(bytes.toString()); }

    // ===== HttpRequestResponse =====
    @Override public HttpRequestResponse httpRequestResponse(HttpRequest request, HttpResponse response) {
        return new StubHttpRequestResponse(request, response);
    }
    @Override public HttpRequestResponse httpRequestResponse(HttpRequest request, HttpResponse response, Annotations annotations) {
        return new StubHttpRequestResponse(request, response);
    }

    // ===== Range & Marker =====
    @Override public Range range(int start, int end) {
        return new StubRange(start, end);
    }
    @Override public Marker marker(Range range) { return new StubMarker(range); }
    @Override public Marker marker(int start, int end) {
        return new StubMarker(start, end);
    }

    // ===== AuditInsertionPoint =====
    @Override public AuditInsertionPoint auditInsertionPoint(String name, HttpRequest baseRequest, int start, int end) {
        return new StubAuditInsertionPoint(name, baseRequest, start, end);
    }

    // ===== AuditIssueDefinition =====
    @Override public AuditIssueDefinition auditIssueDefinition(String name, String background, String remediation, AuditIssueSeverity severity) {
        throw new UnsupportedOperationException("Not implemented in test harness");
    }

    // ===== HttpParameter =====
    @Override public HttpParameter parameter(String name, String value, HttpParameterType type) {
        return new StubHttpParameter(name, value, type);
    }
    @Override public HttpParameter urlParameter(String name, String value) {
        return new StubHttpParameter(name, value, HttpParameterType.URL);
    }
    @Override public HttpParameter bodyParameter(String name, String value) {
        return new StubHttpParameter(name, value, HttpParameterType.BODY);
    }
    @Override public HttpParameter cookieParameter(String name, String value) {
        return new StubHttpParameter(name, value, HttpParameterType.COOKIE);
    }

    // ===== Annotations =====
    @Override public Annotations annotations() { return null; }
    @Override public Annotations annotations(String notes) { return null; }
    @Override public Annotations annotations(HighlightColor color) { return null; }
    @Override public Annotations annotations(String notes, HighlightColor color) { return null; }

    // ===== Everything else - not needed for scan check testing =====
    @Override public SecretKey secretKey(String key) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public InteractionFilter interactionIdFilter(String id) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public InteractionFilter interactionPayloadFilter(String payload) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SiteMapFilter prefixFilter(String prefix) { return new StubSiteMapFilter(prefix); }

    @Override public Selection selection(ByteArray contents) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public Selection selection(int start, int end) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public Selection selection(ByteArray contents, int start, int end) { throw new UnsupportedOperationException("Not implemented"); }

    @Override public AuditConfiguration auditConfiguration(BuiltInAuditConfiguration config) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public CrawlConfiguration crawlConfiguration(String... urls) { throw new UnsupportedOperationException("Not implemented"); }

    // Proxy/handler stubs
    @Override public ProxyRequestReceivedAction proxyRequestReceivedAction(HttpRequest r, Annotations a, MessageReceivedAction mra) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestToBeSentAction proxyRequestToBeSentAction(HttpRequest r, Annotations a, MessageToBeSentAction msa) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseToBeSentAction proxyResponseToReturnAction(HttpResponse r, Annotations a, MessageToBeSentAction msa) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction proxyResponseReceivedAction(HttpResponse r, Annotations a, MessageReceivedAction mra) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public RequestToBeSentAction requestResult(HttpRequest r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public RequestToBeSentAction requestResult(RequestAction action, HttpRequest r, HttpResponse resp, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ResponseReceivedAction responseResult(HttpResponse r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ResponseReceivedAction responseResult(HttpResponse r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public RequestToBeSentAction requestResult(HttpRequest r) { throw new UnsupportedOperationException("Not implemented"); }

    // Intruder stubs
    @Override public HttpRequestTemplate httpRequestTemplate(ByteArray content, List<Range> insertionPoints) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public HttpRequestTemplate httpRequestTemplate(HttpRequest request, List<Range> insertionPoints) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public HttpRequestTemplate httpRequestTemplate(ByteArray content, HttpRequestTemplateGenerationOptions options) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public HttpRequestTemplate httpRequestTemplate(HttpRequest request, HttpRequestTemplateGenerationOptions options) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PayloadProcessingResult payloadProcessingResult(ByteArray processedPayload, PayloadProcessingAction action) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public GeneratedPayload payload(String payload) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public GeneratedPayload payload(ByteArray payload) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public GeneratedPayload payloadEnd() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PayloadProcessingResult usePayload(ByteArray payload) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PayloadProcessingResult skipPayload() { throw new UnsupportedOperationException("Not implemented"); }

    // Proxy intercept stubs
    @Override public ProxyRequestToBeSentAction requestFinalInterceptResultContinueWith(HttpRequest r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestToBeSentAction requestFinalInterceptResultContinueWith(HttpRequest r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestToBeSentAction requestFinalInterceptResultDrop() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseToBeSentAction responseFinalInterceptResultDrop() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseToBeSentAction responseFinalInterceptResultContinueWith(HttpResponse r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseToBeSentAction responseFinalInterceptResultContinueWith(HttpResponse r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultIntercept(HttpResponse r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultIntercept(HttpResponse r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultDoNotIntercept(HttpResponse r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultDoNotIntercept(HttpResponse r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultFollowUserRules(HttpResponse r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultFollowUserRules(HttpResponse r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyResponseReceivedAction responseInitialInterceptResultDrop() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultIntercept(HttpRequest r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultIntercept(HttpRequest r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultDoNotIntercept(HttpRequest r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultDoNotIntercept(HttpRequest r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultFollowUserRules(HttpRequest r) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultFollowUserRules(HttpRequest r, Annotations a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ProxyRequestReceivedAction requestInitialInterceptResultDrop() { throw new UnsupportedOperationException("Not implemented"); }

    @Override public HighlightColor highlightColor(String color) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ActionResult actionResult(HttpRequest request) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public ActionResult actionResult(HttpRequest request, Annotations annotations) { throw new UnsupportedOperationException("Not implemented"); }

    // Persistence stubs
    @Override public PersistedObject persistedObject() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<Boolean> persistedBooleanList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<Short> persistedShortList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<Integer> persistedIntegerList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<Long> persistedLongList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<String> persistedStringList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<ByteArray> persistedByteArrayList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<HttpRequest> persistedHttpRequestList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<HttpResponse> persistedHttpResponseList() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public PersistedList<HttpRequestResponse> persistedHttpRequestResponseList() { throw new UnsupportedOperationException("Not implemented"); }

    // WebSocket stubs
    @Override public TextMessageAction continueWithTextMessage(String m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageAction dropTextMessage() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageAction textMessageAction(String m, MessageAction a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageAction continueWithBinaryMessage(ByteArray m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageAction dropBinaryMessage() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageAction binaryMessageAction(ByteArray m, MessageAction a) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageReceivedAction followUserRulesInitialProxyBinaryMessage(ByteArray m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageReceivedAction followUserRulesInitialProxyTextMessage(String m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageReceivedAction interceptInitialProxyBinaryMessage(ByteArray m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageReceivedAction interceptInitialProxyTextMessage(String m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageReceivedAction dropInitialProxyBinaryMessage() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageReceivedAction dropInitialProxyTextMessage() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageReceivedAction doNotInterceptInitialProxyBinaryMessage(ByteArray m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageReceivedAction doNotInterceptInitialProxyTextMessage(String m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageToBeSentAction continueWithFinalProxyBinaryMessage(ByteArray m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageToBeSentAction continueWithFinalProxyTextMessage(String m) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BinaryMessageToBeSentAction dropFinalProxyBinaryMessage() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public TextMessageToBeSentAction dropFinalProxyTextMessage() { throw new UnsupportedOperationException("Not implemented"); }

    // Menu stubs
    @Override public burp.api.montoya.ui.menu.Menu menu(String caption) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public BasicMenuItem basicMenuItem(String caption) { throw new UnsupportedOperationException("Not implemented"); }

    // Request options
    @Override public RequestOptions requestOptions() { throw new UnsupportedOperationException("Not implemented"); }

    // JSON stubs
    @Override public JsonNode jsonNode(String json) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonArrayNode jsonArrayNode() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonArrayNode jsonArrayNode(List<? extends JsonNode> nodes) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonArrayNode jsonArrayNode(JsonNode... nodes) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonBooleanNode jsonBooleanNode(boolean value) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonNullNode jsonNullNode() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonNumberNode jsonNumberNode(long value) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonNumberNode jsonNumberNode(double value) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonNumberNode jsonNumberNode(Number value) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonObjectNode jsonObjectNode() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonObjectNode jsonObjectNode(Map<String, ? extends JsonNode> entries) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public JsonStringNode jsonStringNode(String value) { throw new UnsupportedOperationException("Not implemented"); }

    // AI stubs
    @Override public PromptOptions promptOptions() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public Message systemMessage(String content) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public Message userMessage(String content) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public Message assistantMessage(String content) { throw new UnsupportedOperationException("Not implemented"); }

    // Settings stubs
    @Override public SettingsPanelBuilder settingsPanel() { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting integerSetting(String name) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting integerSetting(String name, int defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting integerSetting(String name, String description) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting integerSetting(String name, String description, int defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting booleanSetting(String name) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting booleanSetting(String name, boolean defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting booleanSetting(String name, String description) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting booleanSetting(String name, String description, boolean defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting stringSetting(String name) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting stringSetting(String name, String defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting stringSetting(String name, String description, String defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting listSetting(String name, String... values) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting listSetting(String name, List<String> values, String defaultValue) { throw new UnsupportedOperationException("Not implemented"); }
    @Override public SettingsPanelSetting listSetting(String name, String description, List<String> values, String defaultValue) { throw new UnsupportedOperationException("Not implemented"); }

    // Shell stubs
    @Override public ExecuteOptions executeOptions() { throw new UnsupportedOperationException("Not implemented"); }

    // Hotkey stubs
    @Override public burp.api.montoya.ui.hotkey.HotKey hotkey(String key, String description) { throw new UnsupportedOperationException("Not implemented"); }
}
