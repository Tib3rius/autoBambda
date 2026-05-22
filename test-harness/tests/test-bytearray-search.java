// TEST: ByteArray indexOf, countMatches, subArray, regex indexOf
// Searches for markers in the response body using ByteArray methods.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var body = requestResponse.response().body();

// indexOf - find first occurrence of "FINDME" (case-insensitive)
int firstIdx = body.indexOf("FINDME", false);

// countMatches - count all occurrences
int matchCount = body.countMatches("FINDME", false);

// indexOf with Pattern - find "ERR-\\d+" pattern
int regexIdx = body.indexOf(java.util.regex.Pattern.compile("ERR-\\d+"));

// subArray - extract "FINDME" from the first occurrence
var sub = body.subArray(firstIdx, firstIdx + 6);
String extracted = sub.toString();

// Verify all results
if (firstIdx >= 0 && matchCount == 3 && regexIdx >= 0 && extracted.equals("FINDME")) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "ByteArray Test: All Search Methods Work",
            "indexOf=" + firstIdx + ", countMatches=" + matchCount +
                ", regexIdx=" + regexIdx + ", subArray='" + extracted + "'",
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

return AuditResult.auditResult();
