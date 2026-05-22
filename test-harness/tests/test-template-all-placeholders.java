// TEST: All template placeholders ({{method}}, {{path}}, {{url}}, {{header:X}}, {{body}}, {{param:X}})
// Sends a request and verifies each placeholder was resolved in the response.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var rr = http.sendRequest(requestResponse.request());
if (!rr.hasResponse()) {
    return AuditResult.auditResult();
}

var body = rr.response().bodyToString();
var issues = new java.util.ArrayList<String>();

if (!body.contains("METHOD=GET")) issues.add("{{method}} not resolved");
if (!body.contains("PATH=/api/users.json?page=2&limit=10")) issues.add("{{path}} not resolved");
if (!body.contains("URL=http://example.com/api/users.json?page=2&limit=10")) issues.add("{{url}} not resolved");
if (!body.contains("USERAGENT=Mozilla/5.0")) issues.add("{{header:User-Agent}} not resolved");
if (!body.contains("PARAM_PAGE=2")) issues.add("{{param:page}} not resolved");
// Body is empty for GET request, so BODY= should be empty
if (!body.contains("BODY=")) issues.add("{{body}} not present");

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Placeholder Test: All Placeholders Resolved",
            "All 6 placeholder types resolved correctly",
            "N/A",
            rr.request().url(),
            AuditIssueSeverity.INFORMATION,
            AuditIssueConfidence.CERTAIN,
            "", "",
            AuditIssueSeverity.INFORMATION,
            rr
        )
    );
}

return AuditResult.auditResult(
    AuditIssue.auditIssue(
        "Placeholder Test: FAILURES",
        "Failed: " + String.join(", ", issues),
        "N/A",
        rr.request().url(),
        AuditIssueSeverity.HIGH,
        AuditIssueConfidence.CERTAIN,
        "", "",
        AuditIssueSeverity.HIGH,
        rr
    )
);
