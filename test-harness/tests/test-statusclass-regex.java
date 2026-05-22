// TEST: isStatusCodeClass() and contains(Pattern) on request and response

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var resp = requestResponse.response();
var req = requestResponse.request();
var issues = new java.util.ArrayList<String>();

// isStatusCodeClass - 200 should be CLASS_2XX_SUCCESS
if (!resp.isStatusCodeClass(burp.api.montoya.http.message.StatusCodeClass.CLASS_2XX_SUCCESS))
    issues.add("200 not classified as 2XX");

// isStatusCodeClass - 200 should NOT be CLASS_3XX_REDIRECTION
if (resp.isStatusCodeClass(burp.api.montoya.http.message.StatusCodeClass.CLASS_3XX_REDIRECTION))
    issues.add("200 incorrectly classified as 3XX");

// Response regex contains - find "ERR-\d+" pattern
if (!resp.contains(java.util.regex.Pattern.compile("ERR-\\d+")))
    issues.add("response regex ERR-\\d+ not found");

// Request regex contains - find "Host: ..." pattern
if (!req.contains(java.util.regex.Pattern.compile("Host:\\s+example\\.com")))
    issues.add("request regex Host pattern not found");

// Response string contains (case-insensitive)
if (!resp.contains("findme", false))
    issues.add("case-insensitive contains('findme') failed");

// Response string contains (case-sensitive should fail for wrong case)
if (resp.contains("findme", true))
    issues.add("case-sensitive contains('findme') should not match 'FINDME'");

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "StatusClass/Regex Test: All Checks Passed",
            "isStatusCodeClass, contains(Pattern), contains(String) all work correctly",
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
        "StatusClass/Regex Test: FAILURES",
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
