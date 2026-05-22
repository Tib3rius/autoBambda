# Bambda AI Project

This project generates Bambda custom scan checks for Burp Suite Professional using the Montoya API.

## Workflow Rules

- If project is being run from a git repo, **always commit** after any file edits, additions, or deletions. Do not batch up changes without committing.
- **Fix tooling, not bambda code:** When a bambda fails in `test-bambda.sh` but passes `validate.sh` due to missing imports, stubs, or factory methods, fix the test harness — do not work around the limitation in the bambda code. After fixing, update the Test Harness Architecture rules file to reflect the new capabilities.
- **Check existing bambdas** (`bambdas/*.java`) before adding a new one to see if the idea fits better as an update to an existing consolidated bambda rather than a new standalone file. Ask user for confirmation on what to do if an existing bambda is identified.

## Bambda Development Workflow

### Where to look for patterns

When designing a bambda, work from these sources — in this order:

1. **`.claude/rules/bambda-types-and-templates.md`** — canonical passive/active/collaborator skeletons. Start here.
2. **`.claude/rules/api-reference.md`** — every Montoya API call you're likely to need.
3. **`.claude/rules/test-harness-architecture.md`** — what the test harness can and can't simulate.
4. **`.claude/rules/testing-bambdas.md`** — how to run `validate.sh`, `test-bambda.sh`, and false-positive cases.

Do **not** search `test-harness/tests/test-*.java` for bambda patterns. Those files are harness self-tests that exercise the stub framework (response queue, template placeholders, JSON utils) — they are not example scan checks and their shape will mislead a real bambda implementation. The `bambdas/` directory is empty by design in this toolkit.

### Stage 1: Write Raw Java

Create `bambdas/<Name>.java` containing ONLY the Java method body (no YAML, no class wrapper, no imports).

For collaborator checks, also create `bambdas/<Name>.collab.java` containing the `handleInteraction` method body.

**File naming:** Use Normal-Case with hyphens between words (e.g. `Server-Fingerprint.java`). Abbreviations are fully uppercase (e.g. `Missing-HSTS.java`, `Missing-CSP.java`).

**Commenting rules:**
- **Top block comment** (required): Summarize what the check detects, why it matters, and severity rationale.
- **Line comments**: Explain non-obvious logic - why a specific check is made, what a regex matches, why a threshold was chosen. Do NOT comment obvious code like `if (!requestResponse.hasResponse())`.

Example:
```java
/**
 * Detects missing Content-Security-Policy headers.
 * Without CSP, browsers cannot restrict resource origins, increasing exposure
 * to XSS and content injection attacks. Severity: LOW (defense-in-depth).
 */
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

// Check for any CSP header variant (standard and report-only)
if (!requestResponse.response().hasHeader("Content-Security-Policy")
    && !requestResponse.response().hasHeader("Content-Security-Policy-Report-Only")) {
    ...
}
```

### Stage 2: Validate and Test

```bash
# Compile validation (catches syntax/type errors)
bash validate.sh bambdas/<name>.java [passive|active|active-collab]

# Runtime testing (executes against real HTTP data)
bash test-bambda.sh bambdas/<name>.java <type> <request-file> <response-file> [options]
```

### Stage 3: Package into .bambda

```bash
bash package-bambda.sh bambdas/<name>.java "<Check Name>" <function-type>
```

This generates `bambdas/packaged/<name>.bambda` - a YAML file ready for Burp Suite import.

## .bambda File Format

The `.bambda` format is YAML with an embedded Java code block:

```yaml
id: <UUID>
name: "<human-readable name>"
function: <FUNCTION_TYPE>
location: SCANNER
source: |
  /** @author AutoBambdaChecks **/
  <Java code indented 2 spaces>
```

For collaborator checks, an `additionalSources` section is appended automatically when a companion `.collab.java` file exists:

```yaml
additionalSources:
    collaborator: |
      /** @author AutoBambdaChecks **/
      <handleInteraction Java code indented 6 spaces>
```

The `/** @author AutoBambdaChecks **/` line is auto-injected by `package-bambda.sh` - do not include it in the raw Java file.

### Function Types

| Short name (for package-bambda.sh) | YAML value | Meaning |
|---|---|---|
| `passive-request` | `SCAN_CHECK_PASSIVE_PER_REQUEST` | Passive, runs per request |
| `passive-host` | `SCAN_CHECK_PASSIVE_PER_HOST` | Passive, runs once per host |
| `active-request` | `SCAN_CHECK_ACTIVE_PER_REQUEST` | Active, runs per request |
| `active-host` | `SCAN_CHECK_ACTIVE_PER_HOST` | Active, runs once per host |
| `active-insertion-point` | `SCAN_CHECK_ACTIVE_PER_INSERTION_POINT` | Active, runs per insertion point |

## Project Structure

- `bambdas/` - Raw Java snippets (for validation and testing)
- `bambdas/packaged/` - Packaged `.bambda` files (ready for Burp import)
- `montoya-api-2026.4.jar` - Compiled Montoya API (for compilation/testing)
- `montoya-api-2026.4-javadoc.jar` - API documentation
- `validate.sh` - Compile-time validation
- `test-bambda.sh` - Runtime testing
- `run-tests.sh` - Run all harness tests
- `package-bambda.sh` - Package raw Java into `.bambda` YAML
- `test-harness/src/` - Stub Montoya API implementations
- `test-harness/tests/` - Harness test bambdas and data

## Writing Bambdas: Critical Rules

1. **Check for response first** when your detection logic examines response data or uses the baseline response for comparison: `if (!requestResponse.hasResponse()) { return AuditResult.auditResult(); }` — Skip this guard for checks that only examine request data (e.g. sensitive parameters in URLs, insecure request headers).
2. **Return `AuditResult.auditResult()`** (no args) when no issues found
3. **Return `AuditResult.auditResult(issue1, issue2, ...)`** when issues are found
4. **No imports needed** - All Montoya API classes are available
5. **No class/method declarations** - Just write the method body
6. **2-minute timeout** - Keep checks efficient
7. **Active checks: send payloads unencoded** - The insertion point handles encoding
8. **Active checks: prepend `insertionPoint.baseValue()`** for injection payloads — This tests injection in the application's real context (e.g. `42'` not `'`). Exception: payloads that must replace the value entirely (e.g. path traversal `../../etc/passwd`) should NOT prepend.
9. **Add Markers to highlight findings** — **Every** `AuditIssue` must have markers on the evidence `HttpRequestResponse`. There are no exceptions — if you create an issue, it needs markers. Use `withRequestMarkers()` to highlight the payload sent, and `withResponseMarkers()` to highlight what confirmed the finding. Skip a marker only if `indexOf` returns -1 (not found).
   - **String match in response**: Mark the matched string with `response.toByteArray().indexOf()`.
   - **Reflected canary**: Mark the canary in both request and response.
   - **Status code change** (e.g. 200→500): Mark the payload in the request via `insertionPoint.issueHighlights()`, and mark the status line in the response (e.g. `"HTTP/1.1 500"`).
   - **Size differential**: Mark the payload in the request via `insertionPoint.issueHighlights()`.
   - **Header-based finding**: Mark the header in the request or response using `toByteArray().indexOf(headerName, false)`.
   - Use `insertionPoint.issueHighlights(payload)` for request markers in active checks — it returns the correct byte range for the payload within the full request.
10. **Include all relevant evidence in comparative findings** — When detection relies on comparing two or more responses, pass all of them to `AuditIssue.auditIssue()` in logical order: baseline first, then probe(s), then confirmation if applicable. Mark each pair with appropriate markers.
   - **Size/content differentials**: Include the baseline `requestResponse` (mark the status line or Content-Length) and the probe response (mark the payload in the request). The auditor needs both to see the size difference.
   - **Status code changes**: Include the baseline `requestResponse` (mark the status line, e.g. `"HTTP/1.1 200"`) and the probe response (mark the payload + the changed status line, e.g. `"HTTP/1.1 500"`).
   - **Boolean differentials**: Include the true-condition response and the false-condition response. Both demonstrate the behavior change.
   - **Multi-step confirmation**: Include the probe and the confirmation response. Optionally include the baseline if it adds clarity.
   - **Single evidence is sufficient** for: passive checks, reflection-based findings (payload visible in response), error-triggered findings (error message is self-evident), and timing-based findings (the differential is in metadata, not response content).
11. **Never search for short/predictable strings in responses** — When a payload computes a result (e.g. math evaluation for SSTI/EL injection), the expected output must be randomized per scan so it cannot collide with natural response content like dates, timestamps, or IDs. Use `ThreadLocalRandom.current().nextInt(100, 999)` to generate two 3-digit operands; the 5-6 digit product is virtually impossible to match by coincidence. Never hardcode payloads like `{7*7}` and search for `"49"`.
12. **Never use payloads that could dangerously modify target data** — SQL payloads must use `AND` (restricts rows), never `OR` (expands to all rows). `OR 1=1` in a `DELETE WHERE` deletes everything. `OR SLEEP(5)` is also a tautology risk. For SQL detection, use `AND`-based boolean differentials (`AND 1=1` vs `AND 1=2`) or `AND`-based time delays (`AND SLEEP(5)`). For error triggering, use a bare single quote `'` instead of `OR`-based tautologies. Command injection payloads should use non-destructive commands (`sleep`, `timeout`, `cat` of non-sensitive files (e.g. /etc/hostname)) — never `rm`, `cat` of sensitive files, or write operations.
13. **Design detection logic to resist false positives** — Every detection decision must pass this checklist before implementation:
    - **String matching**: Could the searched string appear naturally in non-vulnerable responses? (e.g. short numbers, common words like "error", dates, IDs). If yes, use a randomized canary or require multiple independent indicators.
    - **Size/timing differentials**: Could dynamic content, caching, or network jitter explain the difference? If yes, send a confirmation request and require both to match the pattern.
    - **Status code changes**: Could a WAF, CDN, or rate limiter cause this independently? If yes, compare against a canary (random/invalid value) baseline to filter error-sensitive parameters.
    - **Passive fingerprinting**: Require 3+ simultaneous AND conditions on strings specific enough that no non-target response could match them all.
14. **Deduplicate passive findings via siteMap** — Every passive bambda must query `api().siteMap().issues(SiteMapFilter.prefixFilter(hostUrl))` after the `hasResponse()` guard and skip issues already reported.
    - **Host-level findings** (headers, server info, CORS config): check `reportedNames.contains(issueName)` where `reportedNames` is built from all issues on the host.
    - **Path-level findings** (secrets, errors, endpoint-specific): check `reportedForPath.contains(issueName)` where `reportedForPath` is built from issues matching `pathWithoutQuery()`.
    - Active bambdas do NOT need siteMap dedup (Burp handles per-insertion-point invocation).
15. **Prefix issue detail with bambda name** — The `detail` parameter in `AuditIssue.auditIssue()` must start with `"Bambda: <Check Name> - "` where `<Check Name>` is the `.bambda` file's `name` field (the name passed to `package-bambda.sh`). Example: `"Bambda: Error Body Disclosure - Response contains a 500 status code with ..."`.
16. **No debug logging by default** — Do not include `api().logging().raiseDebugEvent()` calls in bambdas. This method is a troubleshooting aid for diagnosing issues at runtime inside Burp Suite. If a user reports unexpected behavior, suggest adding temporary `raiseDebugEvent` calls at key decision points (e.g. `api().logging().raiseDebugEvent("status=" + response.statusCode())`) and removing them before packaging. See the "Debugging Bambdas" section in the testing rules for details.