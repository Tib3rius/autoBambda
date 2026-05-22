// TEST: Fix 6 - Timing Data
// Sends two requests and compares response times.
// Reports if the second request takes significantly longer (time-based blind).

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var normalReq = requestResponse.request();
var delayReq = normalReq.withAddedHeader("X-Delay", "true");

var rr1 = http.sendRequest(normalReq);
var rr2 = http.sendRequest(delayReq);

if (!rr1.hasResponse() || !rr2.hasResponse()) {
    return AuditResult.auditResult();
}

var timing1 = rr1.timingData();
var timing2 = rr2.timingData();

if (timing1.isEmpty() || timing2.isEmpty()) {
    return AuditResult.auditResult();
}

long ms1 = timing1.get().timeBetweenRequestSentAndStartOfResponse().toMillis();
long ms2 = timing2.get().timeBetweenRequestSentAndStartOfResponse().toMillis();
long diff = ms2 - ms1;

if (diff >= 4000) {
    return AuditResult.auditResult(
        AuditIssue.auditIssue(
            "Timing Test: Significant Delay Detected",
            "First request: " + ms1 + "ms, second request: " + ms2 + "ms, diff: " + diff + "ms",
            "N/A",
            rr2.request().url(),
            AuditIssueSeverity.HIGH,
            AuditIssueConfidence.TENTATIVE,
            "", "",
            AuditIssueSeverity.HIGH,
            rr1, rr2
        )
    );
}

return AuditResult.auditResult();
