// TEST: All implemented AttributeType values
// Verifies LINE_COUNT, WORD_COUNT, PAGE_TITLE, CONTENT_TYPE, LOCATION, HEADER_NAMES, BODY_CONTENT, ETAG_HEADER

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var resp = requestResponse.response();
var attrs = resp.attributes(
    burp.api.montoya.http.message.responses.analysis.AttributeType.LINE_COUNT,
    burp.api.montoya.http.message.responses.analysis.AttributeType.WORD_COUNT,
    burp.api.montoya.http.message.responses.analysis.AttributeType.PAGE_TITLE,
    burp.api.montoya.http.message.responses.analysis.AttributeType.CONTENT_TYPE,
    burp.api.montoya.http.message.responses.analysis.AttributeType.LOCATION,
    burp.api.montoya.http.message.responses.analysis.AttributeType.HEADER_NAMES,
    burp.api.montoya.http.message.responses.analysis.AttributeType.BODY_CONTENT,
    burp.api.montoya.http.message.responses.analysis.AttributeType.ETAG_HEADER
);

int lineCount = attrs.get(0).value();
int wordCount = attrs.get(1).value();
int pageTitleHash = attrs.get(2).value();
int contentTypeHash = attrs.get(3).value();
int locationHash = attrs.get(4).value();
int headerNamesHash = attrs.get(5).value();
int bodyContentHash = attrs.get(6).value();
int etagHash = attrs.get(7).value();

var issues = new java.util.ArrayList<String>();
// The response body has multiple lines
if (lineCount < 5) issues.add("LINE_COUNT=" + lineCount + " (expected >=5)");
// The response has several words
if (wordCount < 5) issues.add("WORD_COUNT=" + wordCount + " (expected >=5)");
// PAGE_TITLE should be hash of "Page Moved" (non-zero)
if (pageTitleHash == 0) issues.add("PAGE_TITLE hash is 0");
// CONTENT_TYPE should be non-zero (text/html; charset=utf-8)
if (contentTypeHash == 0) issues.add("CONTENT_TYPE hash is 0");
// LOCATION should be non-zero (https://example.com/new-page)
if (locationHash == 0) issues.add("LOCATION hash is 0");
// HEADER_NAMES should be non-zero
if (headerNamesHash == 0) issues.add("HEADER_NAMES hash is 0");
// BODY_CONTENT should be non-zero
if (bodyContentHash == 0) issues.add("BODY_CONTENT hash is 0");
// ETAG should be non-zero ("abc123")
if (etagHash == 0) issues.add("ETAG_HEADER hash is 0");

if (issues.isEmpty()) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Attributes Test: All Types Computed",
            "lines=" + lineCount + " words=" + wordCount + " titleHash=" + pageTitleHash +
                " ctHash=" + contentTypeHash + " locHash=" + locationHash +
                " hdrHash=" + headerNamesHash + " bodyHash=" + bodyContentHash + " etagHash=" + etagHash,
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
        "Attributes Test: FAILURES",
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
