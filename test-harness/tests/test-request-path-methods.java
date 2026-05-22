// TEST: Request path(), pathWithoutQuery(), query(), fileExtension(), url()

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var req = requestResponse.request();
var issues = new java.util.ArrayList<String>();

String path = req.path();
if (!"/api/users.json?page=2&limit=10".equals(path))
    issues.add("path='" + path + "' (expected '/api/users.json?page=2&limit=10')");

String pathNoQuery = req.pathWithoutQuery();
if (!"/api/users.json".equals(pathNoQuery))
    issues.add("pathWithoutQuery='" + pathNoQuery + "' (expected '/api/users.json')");

String query = req.query();
if (!"page=2&limit=10".equals(query))
    issues.add("query='" + query + "' (expected 'page=2&limit=10')");

String ext = req.fileExtension();
if (!"json".equals(ext))
    issues.add("fileExtension='" + ext + "' (expected 'json')");

String url = req.url();
if (!url.contains("example.com") || !url.contains("/api/users.json"))
    issues.add("url='" + url + "' (expected to contain example.com and /api/users.json)");

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Request Path Test: All Methods Correct",
            "path, pathWithoutQuery, query, fileExtension, url all correct",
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
        "Request Path Test: FAILURES",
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
