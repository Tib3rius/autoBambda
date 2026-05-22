// TEST: Fix 5 - Parameter Parsing
// Checks if sensitive parameter names appear in URL query string.

if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var sensitiveNames = new String[]{"password", "token", "secret", "api_key"};
var urlParams = requestResponse.request().parameters(
    burp.api.montoya.http.message.params.HttpParameterType.URL
);

for (var param : urlParams) {
    for (var sensitive : sensitiveNames) {
        if (param.name().toLowerCase().contains(sensitive)) {
            return AuditResult.auditResult(
                AuditIssue.auditIssue(
                    "Parameter Test: Sensitive Data in URL",
                    "Parameter '" + param.name() + "' with value '" + param.value() + "' found in URL",
                    "N/A",
                    requestResponse.request().url(),
                    AuditIssueSeverity.HIGH,
                    AuditIssueConfidence.CERTAIN,
                    "", "",
                    AuditIssueSeverity.HIGH,
                    requestResponse
                )
            );
        }
    }
}

return AuditResult.auditResult();
