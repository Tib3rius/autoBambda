/**
 * Harness test: verifies withAddedParameters, withRemovedParameters,
 * withUpdatedParameters actually modify request parameters.
 */
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var issues = new ArrayList<AuditIssue>();
var url = requestResponse.request().url();
var errors = new StringBuilder();

// Test 1: Remove parameter 'q' — URL should no longer contain q=hello
var removed = requestResponse.request()
    .withRemovedParameters(HttpParameter.urlParameter("q", "hello"));
if (removed.url().contains("q=hello")) {
    errors.append("FAIL: withRemovedParameters did not remove q=hello. URL: " + removed.url() + ". ");
}
if (!removed.url().contains("lang=en")) {
    errors.append("FAIL: withRemovedParameters also removed lang=en. URL: " + removed.url() + ". ");
}

// Test 2: Add parameter 'sort=date'
var added = requestResponse.request()
    .withAddedParameters(HttpParameter.urlParameter("sort", "date"));
if (!added.url().contains("sort=date")) {
    errors.append("FAIL: withAddedParameters did not add sort=date. URL: " + added.url() + ". ");
}
if (!added.url().contains("q=hello")) {
    errors.append("FAIL: withAddedParameters lost original q=hello. URL: " + added.url() + ". ");
}

// Test 3: Update parameter 'lang' from 'en' to 'fr'
var updated = requestResponse.request()
    .withUpdatedParameters(HttpParameter.urlParameter("lang", "fr"));
if (!updated.url().contains("lang=fr")) {
    errors.append("FAIL: withUpdatedParameters did not set lang=fr. URL: " + updated.url() + ". ");
}
if (updated.url().contains("lang=en")) {
    errors.append("FAIL: withUpdatedParameters kept old lang=en. URL: " + updated.url() + ". ");
}

// Test 4: Chain remove + add (Open-Redirect pattern)
var chained = requestResponse.request()
    .withRemovedParameters(HttpParameter.urlParameter("q", "hello"))
    .withAddedParameters(HttpParameter.urlParameter("q", "replaced"));
if (!chained.url().contains("q=replaced")) {
    errors.append("FAIL: chained remove+add did not produce q=replaced. URL: " + chained.url() + ". ");
}
if (chained.url().contains("q=hello")) {
    errors.append("FAIL: chained remove+add kept q=hello. URL: " + chained.url() + ". ");
}

if (errors.length() == 0) {
    issues.add(AuditIssue.auditIssue(
        "Parameter Modification Working",
        "All parameter modification tests passed: remove, add, update, and chained remove+add.",
        "", url, AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.INFORMATION, requestResponse));
} else {
    issues.add(AuditIssue.auditIssue(
        "Parameter Modification Failed",
        errors.toString(), "", url,
        AuditIssueSeverity.HIGH, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.HIGH, requestResponse));
}

return AuditResult.auditResult(issues.toArray(new AuditIssue[0]));
