/**
 * Harness test: verifies jsonUtils() implementation — isValidJson, read
 * variants, add, update, remove, and nested path navigation.
 */
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var ju = api().utilities().jsonUtils();
var errors = new StringBuilder();

// isValidJson
if (!ju.isValidJson("{\"key\":\"value\"}")) errors.append("FAIL: valid JSON rejected. ");
if (!ju.isValidJson("[1,2,3]")) errors.append("FAIL: valid array rejected. ");
if (ju.isValidJson("not json")) errors.append("FAIL: invalid JSON accepted. ");
if (ju.isValidJson(null)) errors.append("FAIL: null accepted as valid JSON. ");

// readString
var s = ju.readString("{\"name\":\"test\"}", "name");
if (!"test".equals(s)) errors.append("FAIL: readString expected 'test', got '" + s + "'. ");

// readLong
var l = ju.readLong("{\"count\":42}", "count");
if (l == null || l != 42L) errors.append("FAIL: readLong expected 42, got " + l + ". ");

// readDouble
var d = ju.readDouble("{\"pi\":3.14}", "pi");
if (d == null || Math.abs(d - 3.14) > 0.001) errors.append("FAIL: readDouble expected 3.14, got " + d + ". ");

// readBoolean
var b = ju.readBoolean("{\"active\":true}", "active");
if (b == null || !b) errors.append("FAIL: readBoolean expected true, got " + b + ". ");

// Nested path
var nested = ju.readString("{\"a\":{\"b\":\"deep\"}}", "a.b");
if (!"deep".equals(nested)) errors.append("FAIL: nested path expected 'deep', got '" + nested + "'. ");

// read (returns raw JSON value)
var raw = ju.read("{\"x\":123}", "x");
if (!"123".equals(raw)) errors.append("FAIL: read expected '123', got '" + raw + "'. ");

// add
var added = ju.add("{\"x\":1}", "y", "2");
if (added == null || !added.contains("\"y\"")) errors.append("FAIL: add did not add 'y'. ");

// update
var updated = ju.update("{\"x\":1}", "x", "99");
if (updated == null || !updated.contains("99")) errors.append("FAIL: update did not set x to 99. ");

// remove
var removed = ju.remove("{\"x\":1,\"y\":2}", "x");
if (removed == null || removed.contains("\"x\"")) errors.append("FAIL: remove did not remove 'x'. ");
if (!removed.contains("\"y\"")) errors.append("FAIL: remove also removed 'y'. ");

// null handling
var nullRead = ju.readString("{\"k\":null}", "k");
if (nullRead != null) errors.append("FAIL: readString on null value should return null, got '" + nullRead + "'. ");

var url = requestResponse.request().url();
var issues = new ArrayList<AuditIssue>();

if (errors.length() == 0) {
    issues.add(AuditIssue.auditIssue(
        "JSON Utils All Tests Passed",
        "All jsonUtils() tests passed: isValidJson, readString, readLong, readDouble, "
            + "readBoolean, nested path, read, add, update, remove, null handling.",
        "", url, AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.INFORMATION, requestResponse));
} else {
    issues.add(AuditIssue.auditIssue(
        "JSON Utils Tests Failed",
        errors.toString(), "", url,
        AuditIssueSeverity.HIGH, AuditIssueConfidence.CERTAIN,
        "", "", AuditIssueSeverity.HIGH, requestResponse));
}

return AuditResult.auditResult(issues.toArray(new AuditIssue[0]));
