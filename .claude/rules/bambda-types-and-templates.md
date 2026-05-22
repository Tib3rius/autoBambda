# Bambda Types, Variables & Templates

## What Are Bambdas?

Bambdas are Java code snippets (not full classes) that run inside Burp Suite's scanner. They have access to pre-injected variables and must return an `AuditResult`. Think of them as the **body of a method** - no class declaration, no imports needed.

## Bambda Types & Pre-Injected Variables

### Passive Checks
Analyze existing HTTP traffic without sending new requests.

Available variables:
- `requestResponse` (`HttpRequestResponse`) - The request/response pair to analyze
- `api()` method returns `MontoyaApi` - Full API access

Method signature context: `AuditResult doCheck(HttpRequestResponse requestResponse)`

### Active Checks (Per-Request / Per-Host)
Send modified requests to probe for vulnerabilities. These run once per request or once per host — they do **not** have an insertion point.

Available variables:
- `requestResponse` (`HttpRequestResponse`) - The base request/response pair
- `http` (`Http`) - Send HTTP requests via `http.sendRequest()`
- `api()` method returns `MontoyaApi` - Full API access

Method signature context: `AuditResult doCheck(HttpRequestResponse requestResponse, Http http)`

### Active Checks (Per-Insertion-Point)
Send modified requests to probe for vulnerabilities at each insertion point. This is the only active type that has `insertionPoint`.

Available variables:
- `requestResponse` (`HttpRequestResponse`) - The base request/response pair
- `insertionPoint` (`AuditInsertionPoint`) - The current insertion point being tested
- `http` (`Http`) - Send HTTP requests via `http.sendRequest()`
- `api()` method returns `MontoyaApi` - Full API access

Method signature context: `AuditResult doCheck(HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint, Http http)`

### Collaborator Checks (Active with Collaborator)
Two-file system for out-of-band testing:
- **doCheck** (`<Name>.java`): Send requests with collaborator payloads, check for immediate findings (e.g. reflection). Return empty if no immediate finding — Burp handles interaction polling separately.
- **handleInteraction** (`<Name>.collab.java`): Process a single collaborator interaction and report an issue.

Available variables in doCheck:
- `requestResponse` (`HttpRequestResponse`) - The base request/response pair
- `insertionPoint` (`AuditInsertionPoint`) - The current insertion point being tested
- `http` (`Http`) - Send HTTP requests via `http.sendRequest()`
- `collaboratorClient` (`CollaboratorClient`) - Generate payloads via `collaboratorClient.generatePayload()`
- `api()` method returns `MontoyaApi` - Full API access

Method signature context: `AuditResult doCheck(HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint, Http http, CollaboratorClient collaboratorClient)`

Available variables in handleInteraction:
- `interaction` (`Interaction`) - The collaborator interaction (DNS/HTTP/SMTP)
- `requestResponse` (`HttpRequestResponse`) - The original request/response pair
- `insertionPoint` (`AuditInsertionPoint`) - The insertion point that was tested

Method signature context: `AuditResult handleInteraction(Interaction interaction, HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint)`

## Passive Check Template

```java
/**
 * Detects <what this checks for>.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */
if (!requestResponse.hasResponse()) {  // see "Response Guard" snippet
    return AuditResult.auditResult();
}

// <Detection logic with line comments for non-obvious parts>

// Add response marker to highlight the finding
var evidence = requestResponse;
int markerPos = requestResponse.response().toByteArray().indexOf("<finding>", false);
if (markerPos >= 0) {
    evidence = requestResponse.withResponseMarkers(
        Marker.marker(markerPos, markerPos + "<finding>".length()));
}

return AuditResult.auditResult();
```

## Active Per-Request Check Template

Runs once per request. No insertion point — build probe requests manually from `requestResponse`.

```java
/**
 * Tests for <what this checks for>.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */

// <Build and send probe request(s) using http.sendRequest()>
var probeRequest = requestResponse.request()
    .withMethod("<METHOD>")
    .withPath("<probe_path>")
    .withBody("<probe_body>");
var probeRr = http.sendRequest(probeRequest);

if (!probeRr.hasResponse()) {
    return AuditResult.auditResult();
}

// <Analysis logic with line comments for non-obvious parts>

// Add response marker to highlight the finding
var evidence = probeRr;
int respPos = probeRr.response().toByteArray().indexOf("<finding>", false);
if (respPos >= 0) {
    evidence = probeRr.withResponseMarkers(
        Marker.marker(respPos, respPos + "<finding>".length()));
}

return AuditResult.auditResult();
```

## Active Per-Host Check Template

Runs once per host. No insertion point — send probe requests to fixed endpoints on the target host.

```java
/**
 * Tests for <what this checks for>.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */

// <Build and send probe request(s) to a fixed endpoint>
var probeRequest = requestResponse.request()
    .withMethod("<METHOD>")
    .withPath("<fixed_endpoint>")
    .withBody("<probe_body>");
var probeRr = http.sendRequest(probeRequest);

if (!probeRr.hasResponse()) {
    return AuditResult.auditResult();
}

// <Analysis logic with line comments for non-obvious parts>

// Add response marker to highlight the finding
var evidence = probeRr;
int respPos = probeRr.response().toByteArray().indexOf("<finding>", false);
if (respPos >= 0) {
    evidence = probeRr.withResponseMarkers(
        Marker.marker(respPos, respPos + "<finding>".length()));
}

return AuditResult.auditResult();
```

## Active Per-Insertion-Point Check Template

```java
/**
 * Tests for <what this checks for>.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */
if (!requestResponse.hasResponse()) {  // see "Response Guard" snippet
    return AuditResult.auditResult();
}

var payload = "<test_payload>";
// Prepend base value for injection payloads (omit for replacement payloads like path traversal)
var request = insertionPoint.buildHttpRequestWithPayload(
    ByteArray.byteArray(insertionPoint.baseValue() + payload)
);
var rr = http.sendRequest(request);

if (!rr.hasResponse()) {
    return AuditResult.auditResult();
}

// <Analysis logic with line comments for non-obvious parts>

// Add response marker to highlight the finding, request marker for the payload
var evidence = rr;
int respPos = rr.response().toByteArray().indexOf("<finding>", false);
if (respPos >= 0) {
    evidence = rr.withResponseMarkers(
        Marker.marker(respPos, respPos + "<finding>".length()));
}

return AuditResult.auditResult();
```

## Active Per-Insertion-Point Differential Check Template

Use this template when detection relies on comparing two or more responses (size, status code, boolean differentials). All relevant request/response pairs must be included as evidence.

```java
/**
 * Tests for <what this checks for> via <differential type>.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */
if (!requestResponse.hasResponse()) {  // see "Response Guard" snippet
    return AuditResult.auditResult();
}

// Capture baseline for comparison
var baselineStatus = requestResponse.response().statusCode();
var baselineSize = requestResponse.response().body().length();

var payload = "<test_payload>";
var request = insertionPoint.buildHttpRequestWithPayload(
    ByteArray.byteArray(insertionPoint.baseValue() + payload)
);
var probeRr = http.sendRequest(request);

if (!probeRr.hasResponse()) {
    return AuditResult.auditResult();
}

// <Compare baseline vs probe — check for meaningful differential>

// Mark baseline evidence (e.g. status line showing original status)
var baselineEvidence = requestResponse;
String baselineStatusLine = "HTTP/1.1 " + baselineStatus;
int basePos = requestResponse.response().toByteArray().indexOf(baselineStatusLine, false);
if (basePos >= 0) {
    baselineEvidence = requestResponse.withResponseMarkers(
        Marker.marker(basePos, basePos + baselineStatusLine.length()));
}

// Mark probe evidence (payload in request + changed indicator in response)
var probeEvidence = probeRr;
var highlights = insertionPoint.issueHighlights(ByteArray.byteArray(insertionPoint.baseValue() + payload));
if (!highlights.isEmpty()) {
    probeEvidence = probeRr.withRequestMarkers(Marker.marker(
        highlights.get(0).startIndexInclusive(),
        highlights.get(0).endIndexExclusive()));
}

// Pass baseline first, then probe — auditor sees the comparison
return AuditResult.auditResult(AuditIssue.auditIssue(
    "<Issue Name>",
    "<Detail describing the differential>",
    "<Remediation>",
    requestResponse.request().url(),
    AuditIssueSeverity.<LEVEL>, AuditIssueConfidence.<LEVEL>,
    "<Background>",
    "<Remediation background>",
    AuditIssueSeverity.<LEVEL>,
    baselineEvidence, probeEvidence));
```

## Collaborator Check Templates

### doCheck (`<Name>.java`)

```java
/**
 * Tests for <what this checks for> using out-of-band detection.
 * <Why it matters - 1-2 sentences>.
 * Severity: <LEVEL> (<rationale>).
 */
if (!requestResponse.hasResponse()) {  // see "Response Guard" snippet
    return AuditResult.auditResult();
}

var collabPayload = collaboratorClient.generatePayload();
var collabAddress = collabPayload.toString();

var payload = "<prefix>" + collabAddress;
var request = insertionPoint.buildHttpRequestWithPayload(
    ByteArray.byteArray(insertionPoint.baseValue() + payload)
);
var rr = http.sendRequest(request);

if (!rr.hasResponse()) {
    return AuditResult.auditResult();
}

// <Optional: check for immediate indicators (reflection, errors)>

return AuditResult.auditResult();
```

### handleInteraction (`<Name>.collab.java`)

```java
/**
 * Handles collaborator interactions for <what this checks for>.
 * A <DNS/HTTP/SMTP> interaction confirms <the vulnerability>.
 */
var url = requestResponse.request().url();

return AuditResult.auditResult(AuditIssue.auditIssue(
    "<Issue Name> (Collaborator Confirmed)",
    "A " + interaction.type().name() + " interaction confirmed <finding details>.",
    "<Remediation>",
    url, AuditIssueSeverity.<LEVEL>, AuditIssueConfidence.FIRM,
    "<Background>",
    "<Remediation background>",
    AuditIssueSeverity.<LEVEL>, requestResponse));
```

## Snippets

Reusable code blocks to include in bambdas when the specific conditions apply. Do not include a snippet unless the bambda needs it.

### Response Guard

Checks that the base `requestResponse` has a response before accessing response data. Without this guard, calling methods like `requestResponse.response().statusCode()` will fail when no response exists.

**When to use:** The bambda reads data from `requestResponse.response()` — e.g. examining headers, status code, body content, or using the baseline response for differential comparison.

**When to omit:** The bambda never accesses `requestResponse.response()`. This is common in per-host and per-request active checks that build a fresh probe request and only examine the probe's response (which has its own `probeRr.hasResponse()` guard).

```java
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}
```
