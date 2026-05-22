// TEST: Fix 3 - Extended Template Placeholders
// Sends a TRACE request and checks if the full request is echoed back.
// The response template should use {{request}} to echo the request.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var traceReq = requestResponse.request().withMethod("TRACE");
var rr = http.sendRequest(traceReq);

if (!rr.hasResponse()) {
    return AuditResult.auditResult();
}

// Check if the response body contains the TRACE method
if (rr.response().contains("TRACE", true)) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Template Placeholder Test: TRACE Echoed",
            "The response echoed back the TRACE request",
            "N/A",
            rr.request().url(),
            AuditIssueSeverity.HIGH,
            AuditIssueConfidence.CERTAIN,
            "", "",
            AuditIssueSeverity.HIGH,
            rr
        )
    );
}

return AuditResult.auditResult();
