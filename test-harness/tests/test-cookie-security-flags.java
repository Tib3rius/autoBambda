// TEST: Fix 4 - Cookie Parsing
// Checks for Set-Cookie headers missing Secure or HttpOnly flags.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var cookies = requestResponse.response().cookies();
if (cookies.isEmpty()) {
    return AuditResult.auditResult();
}

// Check if the session cookie exists via hasCookie
if (!requestResponse.response().hasCookie("session")) {
    return AuditResult.auditResult();
}

// Verify we can read the cookie value
var sessionValue = requestResponse.response().cookieValue("session");

// Check the raw Set-Cookie header for missing attributes
for (var header : requestResponse.response().headers()) {
    if (header.name().equalsIgnoreCase("Set-Cookie") && header.value().startsWith("session=")) {
        var rawValue = header.value().toLowerCase();
        boolean hasSecure = rawValue.contains("secure");
        boolean hasHttpOnly = rawValue.contains("httponly");
        if (!hasSecure || !hasHttpOnly) {
            return AuditResult.auditResult(
                AuditIssue.auditIssue(
                    "Cookie Test: Missing Security Attributes",
                    "Cookie 'session' (value: " + sessionValue + ") missing: " +
                        (!hasSecure ? "Secure " : "") + (!hasHttpOnly ? "HttpOnly" : ""),
                    "N/A",
                    requestResponse.request().url(),
                    AuditIssueSeverity.MEDIUM,
                    AuditIssueConfidence.CERTAIN,
                    "", "",
                    AuditIssueSeverity.MEDIUM,
                    requestResponse
                )
            );
        }
    }
}

return AuditResult.auditResult();
