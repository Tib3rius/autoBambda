// TEST: Body parameter parsing and cookie parameter parsing
// POST request with form body and Cookie header.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var req = requestResponse.request();
var issues = new java.util.ArrayList<String>();

// Check body params
var bodyParams = req.parameters(burp.api.montoya.http.message.params.HttpParameterType.BODY);
if (bodyParams.size() != 3) issues.add("body params count=" + bodyParams.size() + " (expected 3)");

String username = req.parameterValue("username", burp.api.montoya.http.message.params.HttpParameterType.BODY);
if (!"admin".equals(username)) issues.add("username=" + username + " (expected admin)");

if (!req.hasParameter("action", burp.api.montoya.http.message.params.HttpParameterType.BODY))
    issues.add("hasParameter(action,BODY) returned false");

// Check cookie params
var cookieParams = req.parameters(burp.api.montoya.http.message.params.HttpParameterType.COOKIE);
if (cookieParams.size() != 2) issues.add("cookie params count=" + cookieParams.size() + " (expected 2)");

String session = req.parameterValue("session", burp.api.montoya.http.message.params.HttpParameterType.COOKIE);
if (!"abc123".equals(session)) issues.add("session cookie=" + session + " (expected abc123)");

String theme = req.parameterValue("theme", burp.api.montoya.http.message.params.HttpParameterType.COOKIE);
if (!"dark".equals(theme)) issues.add("theme cookie=" + theme + " (expected dark)");

// Check URL params (should be empty for POST /submit)
var urlParams = req.parameters(burp.api.montoya.http.message.params.HttpParameterType.URL);
if (!urlParams.isEmpty()) issues.add("url params should be empty but got " + urlParams.size());

// Check general parameter() without type
var anyParam = req.parameter("password");
if (anyParam == null || !"secret".equals(anyParam.value()))
    issues.add("parameter(password) value=" + (anyParam != null ? anyParam.value() : "null"));

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Body/Cookie Params Test: All Parsed Correctly",
            "3 body params, 2 cookie params, all values correct",
            "N/A",
            requestResponse.request().url(),
            AuditIssueSeverity.INFORMATION,
            AuditIssueConfidence.CERTAIN,
            "", "",
            AuditIssueSeverity.INFORMATION,
            requestResponse
        )
    );
}

return AuditResult.auditResult(
    AuditIssue.auditIssue(
        "Body/Cookie Params Test: FAILURES",
        "Failed: " + String.join(", ", issues),
        "N/A",
        requestResponse.request().url(),
        AuditIssueSeverity.HIGH,
        AuditIssueConfidence.CERTAIN,
        "", "",
        AuditIssueSeverity.HIGH,
        requestResponse
    )
);
