// TEST: Response queue exhaustion - last response reused when queue runs out
// Only 1 active response provided but 3 requests sent.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var rr1 = http.sendRequest(requestResponse.request());
var rr2 = http.sendRequest(requestResponse.request());
var rr3 = http.sendRequest(requestResponse.request());

if (!rr1.hasResponse() || !rr2.hasResponse() || !rr3.hasResponse()) {
    return AuditResult.auditResult();
}

int code1 = rr1.response().statusCode();
int code2 = rr2.response().statusCode();
int code3 = rr3.response().statusCode();

// All three should get 200 (the single queued response reused)
if (code1 == 200 && code2 == 200 && code3 == 200) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Queue Exhaustion Test: Last Response Reused",
            "All 3 requests got status " + code1 + " from single queued response",
            "N/A",
            rr1.request().url(),
            AuditIssueSeverity.INFORMATION,
            AuditIssueConfidence.CERTAIN,
            "", "",
            AuditIssueSeverity.INFORMATION,
            rr1
        )
    );
}

return AuditResult.auditResult();
