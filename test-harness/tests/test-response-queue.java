// TEST: Fix 1 - Response Queue
// Sends two requests and compares status codes.
// First response should be 200, second should be 403.
// Reports issue if behavior differs (auth bypass indicator).

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var normalReq = requestResponse.request();
var modifiedReq = normalReq.withMethod("DELETE");

var rr1 = http.sendRequest(normalReq);
var rr2 = http.sendRequest(modifiedReq);

if (!rr1.hasResponse() || !rr2.hasResponse()) {
    return AuditResult.auditResult();
}

int code1 = rr1.response().statusCode();
int code2 = rr2.response().statusCode();

if (code1 != code2) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Response Queue Test: Status Diff Detected",
            "First request returned " + code1 + ", second returned " + code2,
            "N/A",
            rr1.request().url(),
            AuditIssueSeverity.MEDIUM,
            AuditIssueConfidence.FIRM,
            "", "",
            AuditIssueSeverity.MEDIUM,
            rr1, rr2
        )
    );
}

return AuditResult.auditResult();
