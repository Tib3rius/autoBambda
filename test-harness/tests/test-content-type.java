/**
 * Harness test: verifies request.contentType() parses Content-Type header.
 * JSON request → ContentType.JSON, form request → ContentType.URL_ENCODED.
 */
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var ct = requestResponse.request().contentType();
var issues = new ArrayList<AuditIssue>();

// Check JSON Content-Type
if (ct == ContentType.JSON) {
    issues.add(AuditIssue.auditIssue(
        "ContentType JSON detected",
        "request.contentType() returned JSON as expected.",
        "", requestResponse.request().url(),
        AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.INFORMATION, requestResponse));
}

// Check URL_ENCODED Content-Type
if (ct == ContentType.URL_ENCODED) {
    issues.add(AuditIssue.auditIssue(
        "ContentType URL_ENCODED detected",
        "request.contentType() returned URL_ENCODED as expected.",
        "", requestResponse.request().url(),
        AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.INFORMATION, requestResponse));
}

// Check NONE for requests without Content-Type
if (ct == ContentType.NONE) {
    issues.add(AuditIssue.auditIssue(
        "ContentType NONE detected",
        "request.contentType() returned NONE for request without Content-Type.",
        "", requestResponse.request().url(),
        AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.INFORMATION, requestResponse));
}

if (issues.isEmpty()) return AuditResult.auditResult();
return AuditResult.auditResult(issues.toArray(new AuditIssue[0]));
