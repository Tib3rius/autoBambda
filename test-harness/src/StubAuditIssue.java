import burp.api.montoya.collaborator.Interaction;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.scanner.audit.issues.*;

import java.util.Collections;
import java.util.List;

public class StubAuditIssue implements AuditIssue {
    private final String name;
    private final String detail;
    private final String remediation;
    private final String baseUrl;
    private final AuditIssueSeverity severity;
    private final AuditIssueConfidence confidence;
    private final String background;
    private final String remediationBackground;
    private final AuditIssueSeverity typicalSeverity;
    private final List<HttpRequestResponse> requestResponses;

    public StubAuditIssue(String name, String detail, String remediation, String baseUrl,
                           AuditIssueSeverity severity, AuditIssueConfidence confidence,
                           String background, String remediationBackground,
                           AuditIssueSeverity typicalSeverity, List<HttpRequestResponse> requestResponses) {
        this.name = name;
        this.detail = detail;
        this.remediation = remediation;
        this.baseUrl = baseUrl;
        this.severity = severity;
        this.confidence = confidence;
        this.background = background;
        this.remediationBackground = remediationBackground;
        this.typicalSeverity = typicalSeverity;
        this.requestResponses = requestResponses != null ? requestResponses : Collections.emptyList();
    }

    @Override public String name() { return name; }
    @Override public String detail() { return detail; }
    @Override public String remediation() { return remediation; }
    @Override public HttpService httpService() { return null; }
    @Override public String baseUrl() { return baseUrl; }
    @Override public AuditIssueSeverity severity() { return severity; }
    @Override public AuditIssueConfidence confidence() { return confidence; }
    @Override public List<HttpRequestResponse> requestResponses() { return requestResponses; }
    @Override public List<Interaction> collaboratorInteractions() { return Collections.emptyList(); }
    @Override public AuditIssueDefinition definition() { return null; }
}
