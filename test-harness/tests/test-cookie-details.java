// TEST: Cookie domain() and path() parsing

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var resp = requestResponse.response();
var issues = new java.util.ArrayList<String>();

var cookie = resp.cookie("token");
if (cookie == null) {
    issues.add("cookie 'token' not found");
} else {
    if (!".example.com".equals(cookie.domain()))
        issues.add("domain='" + cookie.domain() + "' (expected '.example.com')");
    if (!"/api".equals(cookie.path()))
        issues.add("path='" + cookie.path() + "' (expected '/api')");
    if (!"xyz789".equals(cookie.value()))
        issues.add("value='" + cookie.value() + "' (expected 'xyz789')");
}

// Also verify cookieValue shortcut
String val = resp.cookieValue("token");
if (!"xyz789".equals(val))
    issues.add("cookieValue='" + val + "' (expected 'xyz789')");

// Verify hasCookie
if (!resp.hasCookie("token"))
    issues.add("hasCookie('token') returned false");
if (resp.hasCookie("nonexistent"))
    issues.add("hasCookie('nonexistent') returned true");

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Cookie Details Test: All Parsed Correctly",
            "domain=.example.com, path=/api, value=xyz789",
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
        "Cookie Details Test: FAILURES",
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
