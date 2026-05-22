# Testing Bambdas Without Burp

## 1. Compile Validation (validate.sh)

Catches syntax errors, type mismatches, and missing methods:

```bash
bash validate.sh bambdas/<name>.java [passive|active|active-collab]
```

## 2. Runtime Testing (test-bambda.sh)

Executes the Bambda against real HTTP data using stub Montoya API implementations. This is possible because `ObjectFactoryLocator.FACTORY` (the internal factory backing all static methods like `AuditResult.auditResult()`, `AuditIssue.auditIssue()`, `ByteArray.byteArray()`) can be set to our own `StubObjectFactory` implementation.

```bash
bash test-bambda.sh <bambda-file> <type> <request-file> <response-file> [options]
```

**Arguments:**
- `bambda-file` - Path to the raw `.java` snippet
- `type` - `passive`, `active`, or `active-collab`
- `request-file` - File containing raw HTTP request
- `response-file` - File containing raw HTTP response (use `none` for no response)

**Options:**
- `--expect-issue <name>` - Assert an issue name is found (substring match)
- `--expect-no-issues` - Assert zero issues returned
- `--expect-issues <n>` - Assert exactly n issues
- `--expect-severity <sev>` - Assert severity (HIGH/MEDIUM/LOW/INFORMATION)
- `--expect-confidence <con>` - Assert confidence (CERTAIN/FIRM/TENTATIVE)
- `--service <url>` - Override HTTP service (e.g. `https://example.com:443`)
- `--active-response <file>` - Response template for `http.sendRequest()` (repeatable, forms a queue)
- `--response-delay <ms>` - Simulated delay in ms for the next `--active-response`
- `--interaction <type>` - Simulate a collaborator interaction (DNS/HTTP/SMTP, repeatable)

**Active response templates** support placeholders replaced with values from the outgoing request:

| Placeholder | Replaced with |
|---|---|
| `{{header:Name}}` | Request header value |
| `{{method}}` | Request method (GET, POST, etc.) |
| `{{path}}` | Request path (with query) |
| `{{url}}` | Full request URL |
| `{{body}}` | Request body |
| `{{request}}` | Full raw request |
| `{{param:name}}` | Named parameter value |

**Response queue:** Multiple `--active-response` flags form an ordered queue. Each `http.sendRequest()` call pops the next response. When exhausted, the last response is reused. Use `--response-delay` before `--active-response` to set timing for that response.

**Examples:**
```bash
# Passive: expect issue when CSP missing
bash test-bambda.sh bambdas/csp.java passive req.txt resp-no-csp.txt \
    --expect-issue "CSP" --expect-severity LOW

# Active: test CORS reflection with header template
bash test-bambda.sh bambdas/cors.java active req.txt resp.txt \
    --active-response cors-reflect.txt --expect-issue "CORS"

# Active: response queue with different status codes
bash test-bambda.sh bambdas/verb-tamper.java active req.txt resp.txt \
    --active-response resp-200.txt --active-response resp-403.txt

# Active: timing-based test with delays
bash test-bambda.sh bambdas/blind-sqli.java active req.txt resp.txt \
    --response-delay 100 --active-response fast.txt \
    --response-delay 5000 --active-response slow.txt

# Active-collab: test collaborator interaction handling
bash test-bambda.sh bambdas/email-inj.java active-collab req.txt resp.txt \
    --active-response resp-200.txt --interaction DNS \
    --expect-issue "Collaborator Confirmed"
```

## 2b. False Positive Testing

Every bambda **must** include at least one `--expect-no-issues` test case with a response designed to trigger plausible false positives. The goal is to prove the detection logic does NOT fire on benign content.

**What to include in false positive test responses:**
- **For math/expression checks**: Responses containing the expected result string in a natural context (dates, timestamps, IDs, pagination)
- **For error-based checks**: Generic error pages with words like "error", "warning", "invalid" that aren't from the targeted technology
- **For size/timing differentials**: Responses with minor natural variation (different ad content, timestamps, CSRF tokens)
- **For header-based checks**: Responses with similar but unrelated headers

**Example:**
```bash
# False positive: response contains "49" naturally (in a date), should NOT trigger SSTI
bash test-bambda.sh bambdas/Template-Path-Injection.java active req.txt resp-with-dates.txt \
    --active-response resp-with-dates.txt --expect-no-issues

# False positive: generic 500 error, should NOT trigger SQL injection
bash test-bambda.sh bambdas/Injection-Canary.java active req.txt generic-500.txt \
    --active-response generic-500.txt --expect-no-issues
```

If a false positive test fails (i.e., the bambda reports an issue on benign content), the detection logic must be tightened before packaging.

## 2c. Debugging Bambdas

Bambdas can emit debug messages visible in Burp Suite's event log:

```java
api().logging().raiseDebugEvent("message");
```

**Do not include debug logging in bambdas by default.** It is a troubleshooting aid for when a bambda behaves unexpectedly in Burp (e.g. never fires, fires on the wrong content, or produces incorrect markers). Add calls temporarily to trace control flow and variable state, then remove them before packaging.

**Example usage:**
```java
api().logging().raiseDebugEvent("Status code: " + response.statusCode());
api().logging().raiseDebugEvent("Header present: " + response.hasHeader("X-Custom"));
api().logging().raiseDebugEvent("Body length: " + response.body().length());
```

**When to suggest:** If a user reports that a bambda isn't working as expected in Burp, suggest adding `raiseDebugEvent` calls at key decision points to inspect runtime values. This is particularly useful for issues that don't reproduce in the test harness (e.g. encoding differences, real-world response variations).

## 3. Run All Harness Tests

If runtime testing keeps failing for no good reason, the following command can be run to determine if the test harness itself is still working.

```bash
bash run-tests.sh
```

## 4. Package for Burp

```bash
bash package-bambda.sh bambdas/<name>.java "<Check Name>" <function-type>
```
