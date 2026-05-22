// TEST: Fix 2 - keywordCounts() and attributes()
// Uses keywordCounts to count occurrences of "error" in response body.
// Uses attributes to check STATUS_CODE and CONTENT_LENGTH.
// Reports issue if "error" appears 2+ times.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var counts = requestResponse.response().keywordCounts("error", "warning");
int errorCount = counts.get(0).count();
int warningCount = counts.get(1).count();

var attrs = requestResponse.response().attributes(
    burp.api.montoya.http.message.responses.analysis.AttributeType.STATUS_CODE,
    burp.api.montoya.http.message.responses.analysis.AttributeType.CONTENT_LENGTH
);
int statusAttr = attrs.get(0).value();
int lengthAttr = attrs.get(1).value();

if (errorCount >= 2) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Keyword/Attribute Test: Errors Detected",
            "Found " + errorCount + " errors, " + warningCount + " warnings. Status attr: " + statusAttr + ", Length attr: " + lengthAttr,
            "N/A",
            requestResponse.request().url(),
            AuditIssueSeverity.MEDIUM,
            AuditIssueConfidence.FIRM,
            "", "",
            AuditIssueSeverity.MEDIUM,
            requestResponse
        )
    );
}

return AuditResult.auditResult();
