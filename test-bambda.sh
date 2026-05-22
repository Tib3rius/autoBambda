#!/bin/bash
# Runtime-tests a Bambda custom scan check by executing it against
# provided HTTP request/response data using stub Montoya API implementations.
#
# Usage:
#   bash test-bambda.sh <bambda-file> <type> <request-file> <response-file> [options]
#
# Arguments:
#   bambda-file     Path to the Bambda .java snippet
#   type            "passive", "active", or "active-collab"
#   request-file    Path to file containing raw HTTP request
#   response-file   Path to file containing raw HTTP response (use "none" for no response)
#
# Options:
#   --expect-issue <name>     Expect an issue with this name (substring match)
#   --expect-no-issues        Expect zero issues
#   --expect-severity <sev>   Expect issue severity (HIGH, MEDIUM, LOW, INFORMATION)
#   --expect-confidence <con> Expect issue confidence (CERTAIN, FIRM, TENTATIVE)
#   --expect-issues <n>       Expect exactly n issues
#   --service <url>           Override HTTP service (e.g. https://example.com:443)
#   --active-response <file>  Response template for http.sendRequest() (repeatable, forms a queue)
#   --response-delay <ms>     Delay in ms for the next --active-response (or all if before any)
#   --interaction <type>      Simulate a collaborator interaction (DNS/HTTP/SMTP, repeatable)
#
# Response templates support placeholders:
#   {{header:Name}}   - replaced with the request header value
#   {{method}}        - replaced with the request method
#   {{path}}          - replaced with the request path
#   {{url}}           - replaced with the full request URL
#   {{body}}          - replaced with the request body
#   {{request}}       - replaced with the full raw request
#   {{param:name}}    - replaced with the named parameter value
#
# Examples:
#   bash test-bambda.sh bambdas/csp-check.java passive req.txt resp.txt --expect-issue "CSP"
#   bash test-bambda.sh bambdas/cors.java active req.txt resp.txt --active-response cors-resp.txt
#   bash test-bambda.sh bambdas/verb.java active req.txt resp.txt \
#       --active-response resp-200.txt --active-response resp-403.txt
#   bash test-bambda.sh bambdas/timing.java active req.txt resp.txt \
#       --response-delay 100 --active-response fast.txt \
#       --response-delay 5000 --active-response slow.txt

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
API_JAR="$SCRIPT_DIR/montoya-api-2026.4.jar"
HARNESS_CLASSES="$SCRIPT_DIR/test-harness/classes"
HARNESS_SRC="$SCRIPT_DIR/test-harness/src"
TMP_DIR=$(mktemp -d)

# Helper: build classpath using correct separator and Windows paths if needed
build_cp() {
    local sep=":"
    if command -v cygpath &>/dev/null; then
        sep=";"
        local result=""
        for p in "$@"; do
            [ -n "$result" ] && result="${result}${sep}"
            result="${result}$(cygpath -w "$p")"
        done
        echo "$result"
    else
        local IFS=":"
        echo "$*"
    fi
}

cleanup() {
    rm -rf "$TMP_DIR"
}
trap cleanup EXIT

# ===== Parse arguments =====
if [ "$#" -lt 4 ]; then
    echo "Usage: bash test-bambda.sh <bambda-file> <type> <request-file> <response-file> [options]"
    echo ""
    echo "Options:"
    echo "  --expect-issue <name>      Expect an issue containing this name"
    echo "  --expect-no-issues         Expect zero issues"
    echo "  --expect-severity <sev>    Expect issue severity (HIGH/MEDIUM/LOW/INFORMATION)"
    echo "  --expect-confidence <con>  Expect issue confidence (CERTAIN/FIRM/TENTATIVE)"
    echo "  --service <url>            HTTP service URL (e.g. https://example.com)"
    echo "  --active-response <file>   Response file for http.sendRequest() (active only)"
    echo "  --interaction <type>       Simulate collaborator interaction (DNS/HTTP/SMTP)"
    exit 1
fi

BAMBDA_FILE="$1"
CHECK_TYPE="$2"
REQUEST_FILE="$3"
RESPONSE_FILE="$4"
shift 4

EXPECT_ISSUE=""
EXPECT_NO_ISSUES=false
EXPECT_SEVERITY=""
EXPECT_CONFIDENCE=""
EXPECT_ISSUES=""
SERVICE_URL=""
ACTIVE_RESPONSE_FILES=()
RESPONSE_DELAYS=()
NEXT_DELAY=""
INTERACTION_TYPES=()

while [ "$#" -gt 0 ]; do
    case "$1" in
        --expect-issue) EXPECT_ISSUE="$2"; shift 2 ;;
        --expect-no-issues) EXPECT_NO_ISSUES=true; shift ;;
        --expect-severity) EXPECT_SEVERITY="$2"; shift 2 ;;
        --expect-confidence) EXPECT_CONFIDENCE="$2"; shift 2 ;;
        --expect-issues) EXPECT_ISSUES="$2"; shift 2 ;;
        --service) SERVICE_URL="$2"; shift 2 ;;
        --response-delay) NEXT_DELAY="$2"; shift 2 ;;
        --active-response)
            ACTIVE_RESPONSE_FILES+=("$2")
            RESPONSE_DELAYS+=("${NEXT_DELAY:-0}")
            NEXT_DELAY=""
            shift 2 ;;
        --interaction) INTERACTION_TYPES+=("$2"); shift 2 ;;
        *) echo "Unknown option: $1"; exit 1 ;;
    esac
done

# ===== Validate inputs =====
for f in "$BAMBDA_FILE" "$API_JAR"; do
    if [ ! -f "$f" ]; then echo "Error: File not found: $f"; exit 1; fi
done

if [ ! -f "$REQUEST_FILE" ]; then echo "Error: Request file not found: $REQUEST_FILE"; exit 1; fi
if [ "$RESPONSE_FILE" != "none" ] && [ ! -f "$RESPONSE_FILE" ]; then
    echo "Error: Response file not found: $RESPONSE_FILE"; exit 1
fi

# ===== Ensure stubs are compiled (recompile if any source is newer than classes) =====
NEEDS_COMPILE=false
if [ ! -f "$HARNESS_CLASSES/StubObjectFactory.class" ]; then
    NEEDS_COMPILE=true
else
    for src in "$HARNESS_SRC"/Stub*.java; do
        if [ "$src" -nt "$HARNESS_CLASSES/StubObjectFactory.class" ]; then
            NEEDS_COMPILE=true
            break
        fi
    done
fi
if [ "$NEEDS_COMPILE" = true ]; then
    echo "Compiling test harness stubs..."
    mkdir -p "$HARNESS_CLASSES"
    javac -cp "$(build_cp "$API_JAR")" -d "$HARNESS_CLASSES" "$HARNESS_SRC"/Stub*.java 2>&1
fi

# ===== Copy test data =====
cp "$REQUEST_FILE" "$TMP_DIR/request.txt"
if [ "$RESPONSE_FILE" != "none" ]; then
    cp "$RESPONSE_FILE" "$TMP_DIR/response.txt"
fi

# Copy active response queue files and delays
RESP_COUNT=${#ACTIVE_RESPONSE_FILES[@]}
echo "$RESP_COUNT" > "$TMP_DIR/active_response_count.txt"
for i in "${!ACTIVE_RESPONSE_FILES[@]}"; do
    cp "${ACTIVE_RESPONSE_FILES[$i]}" "$TMP_DIR/active_response_$i.txt"
    echo "${RESPONSE_DELAYS[$i]}" > "$TMP_DIR/active_delay_$i.txt"
done

# Copy interaction types for collaborator testing
INTERACTION_COUNT=${#INTERACTION_TYPES[@]}
echo "$INTERACTION_COUNT" > "$TMP_DIR/interaction_count.txt"
for i in "${!INTERACTION_TYPES[@]}"; do
    echo "${INTERACTION_TYPES[$i]}" > "$TMP_DIR/interaction_$i.txt"
done

# ===== Read Bambda code =====
BAMBDA_CODE=$(cat "$BAMBDA_FILE")

# ===== Generate test runner =====
cat > "$TMP_DIR/BambdaTestRunner.java" << 'JAVA_HEADER'
import burp.api.montoya.internal.ObjectFactoryLocator;
import burp.api.montoya.*;
import burp.api.montoya.core.*;
import burp.api.montoya.http.*;
import burp.api.montoya.http.message.*;
import burp.api.montoya.http.message.requests.*;
import burp.api.montoya.http.message.responses.*;
import burp.api.montoya.http.message.responses.analysis.*;
import burp.api.montoya.http.message.params.*;
import burp.api.montoya.http.handler.*;
import burp.api.montoya.http.sessions.*;
import burp.api.montoya.scanner.*;
import burp.api.montoya.scanner.audit.*;
import burp.api.montoya.scanner.audit.issues.*;
import burp.api.montoya.scanner.audit.insertionpoint.*;
import burp.api.montoya.scanner.scancheck.*;
import burp.api.montoya.collaborator.*;
import burp.api.montoya.sitemap.*;
import burp.api.montoya.utilities.*;

import java.io.*;
import java.math.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.regex.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class BambdaTestRunner {

    /**
     * Http stub with response queue and template placeholder resolution.
     * Supports: {{header:Name}}, {{method}}, {{path}}, {{url}},
     *           {{body}}, {{request}}, {{param:name}}
     * Each sendRequest() call pops the next response from the queue.
     * When the queue is exhausted, the last response is reused.
     */
    static class TestHttp implements Http {
        private final List<String> responseTemplates;
        private final List<Long> responseDelays;
        private int callIndex = 0;

        TestHttp(List<String> responseTemplates, List<Long> responseDelays) {
            this.responseTemplates = responseTemplates;
            this.responseDelays = responseDelays;
        }

        private String resolveTemplate(String template, HttpRequest request) {
            String resolved = template;

            // {{method}}
            resolved = resolved.replace("{{method}}", request.method());
            // {{path}}
            resolved = resolved.replace("{{path}}", request.path());
            // {{url}}
            resolved = resolved.replace("{{url}}", request.url());
            // {{body}}
            resolved = resolved.replace("{{body}}", request.bodyToString());
            // {{request}}
            resolved = resolved.replace("{{request}}", request.toString());

            // {{header:Name}}
            java.util.regex.Pattern hp = java.util.regex.Pattern.compile("\\{\\{header:([^}]+)\\}\\}");
            java.util.regex.Matcher hm = hp.matcher(resolved);
            StringBuilder sb = new StringBuilder();
            while (hm.find()) {
                String headerName = hm.group(1);
                String headerVal = request.headerValue(headerName);
                hm.appendReplacement(sb, headerVal != null ? java.util.regex.Matcher.quoteReplacement(headerVal) : "");
            }
            hm.appendTail(sb);
            resolved = sb.toString();

            // {{param:name}}
            java.util.regex.Pattern pp = java.util.regex.Pattern.compile("\\{\\{param:([^}]+)\\}\\}");
            java.util.regex.Matcher pm = pp.matcher(resolved);
            sb = new StringBuilder();
            while (pm.find()) {
                String paramName = pm.group(1);
                String paramVal = request.parameterValue(paramName);
                pm.appendReplacement(sb, paramVal != null ? java.util.regex.Matcher.quoteReplacement(paramVal) : "");
            }
            pm.appendTail(sb);
            resolved = sb.toString();

            return resolved;
        }

        @Override
        public HttpRequestResponse sendRequest(HttpRequest request) {
            if (responseTemplates.isEmpty()) {
                return new StubHttpRequestResponse(request, null);
            }

            // Use current index, or last template if queue exhausted
            int idx = Math.min(callIndex, responseTemplates.size() - 1);
            String template = responseTemplates.get(idx);
            long delayMs = idx < responseDelays.size() ? responseDelays.get(idx) : 0;
            callIndex++;

            String resolved = resolveTemplate(template, request);
            HttpResponse resp = StubHttpResponse.parse(resolved);
            StubTimingData timing = new StubTimingData(delayMs);
            return new StubHttpRequestResponse(request, resp, timing);
        }

        @Override
        public HttpRequestResponse sendRequest(HttpRequest request, HttpMode httpMode) {
            return sendRequest(request);
        }

        @Override
        public HttpRequestResponse sendRequest(HttpRequest request, HttpMode httpMode, String connectionId) {
            return sendRequest(request);
        }

        @Override
        public HttpRequestResponse sendRequest(HttpRequest request, RequestOptions options) {
            return sendRequest(request);
        }

        @Override
        public List<HttpRequestResponse> sendRequests(List<HttpRequest> requests) {
            List<HttpRequestResponse> results = new ArrayList<>();
            for (HttpRequest req : requests) results.add(sendRequest(req));
            return results;
        }

        @Override
        public List<HttpRequestResponse> sendRequests(List<HttpRequest> requests, HttpMode httpMode) {
            return sendRequests(requests);
        }

        @Override
        public burp.api.montoya.http.message.responses.analysis.ResponseKeywordsAnalyzer createResponseKeywordsAnalyzer(List<String> keywords) {
            throw new UnsupportedOperationException("Not implemented in test harness");
        }

        @Override
        public burp.api.montoya.http.message.responses.analysis.ResponseVariationsAnalyzer createResponseVariationsAnalyzer() {
            throw new UnsupportedOperationException("Not implemented in test harness");
        }

        @Override
        public Registration registerHttpHandler(HttpHandler handler) {
            throw new UnsupportedOperationException("Not implemented in test harness");
        }

        @Override
        public Registration registerSessionHandlingAction(SessionHandlingAction action) {
            throw new UnsupportedOperationException("Not implemented in test harness");
        }

        @Override
        public CookieJar cookieJar() {
            throw new UnsupportedOperationException("Not implemented in test harness");
        }
    }

    private static MontoyaApi _api = new StubMontoyaApi();
    private static MontoyaApi api() { return _api; }

    public static void main(String[] args) throws Exception {
        // Initialize the object factory so static methods work
        ObjectFactoryLocator.FACTORY = new StubObjectFactory();

        String basePath = args[0];
        String checkType = args[1];
        String serviceUrl = args.length > 2 ? args[2] : "";

        // Read request
        String rawRequest = Files.readString(Path.of(basePath, "request.txt"));

        // Read response
        StubHttpResponse response = null;
        Path respPath = Path.of(basePath, "response.txt");
        if (Files.exists(respPath)) {
            response = StubHttpResponse.parse(Files.readString(respPath));
        }

        // Parse service
        StubHttpService service = null;
        if (!serviceUrl.isEmpty()) {
            service = StubHttpService.fromUrl(serviceUrl);
        }

        StubHttpRequest request = StubHttpRequest.parse(rawRequest, service);
        HttpRequestResponse requestResponse = new StubHttpRequestResponse(request, response);

        // Read active response queue
        List<String> responseTemplates = new ArrayList<>();
        List<Long> responseDelays = new ArrayList<>();
        int respCount = 0;
        Path countPath = Path.of(basePath, "active_response_count.txt");
        if (Files.exists(countPath)) {
            respCount = Integer.parseInt(Files.readString(countPath).trim());
        }
        for (int i = 0; i < respCount; i++) {
            Path rp = Path.of(basePath, "active_response_" + i + ".txt");
            if (Files.exists(rp)) {
                responseTemplates.add(Files.readString(rp));
            }
            Path dp = Path.of(basePath, "active_delay_" + i + ".txt");
            if (Files.exists(dp)) {
                responseDelays.add(Long.parseLong(Files.readString(dp).trim()));
            } else {
                responseDelays.add(0L);
            }
        }

        // Read interaction types for collaborator testing
        List<String> interactionTypes = new ArrayList<>();
        Path intCountPath = Path.of(basePath, "interaction_count.txt");
        if (Files.exists(intCountPath)) {
            int intCount = Integer.parseInt(Files.readString(intCountPath).trim());
            for (int i = 0; i < intCount; i++) {
                Path ip = Path.of(basePath, "interaction_" + i + ".txt");
                if (Files.exists(ip)) {
                    interactionTypes.add(Files.readString(ip).trim().toUpperCase());
                }
            }
        }

        // Build insertion point for active checks
        AuditInsertionPoint insertionPoint = null;
        if (checkType.equals("active") || checkType.equals("active-collab")) {
            String rawReq = request.toString();
            int qMark = rawReq.indexOf('?');
            int eqSign = qMark >= 0 ? rawReq.indexOf('=', qMark) : -1;
            int ampOrSpace = -1;
            if (eqSign >= 0) {
                int amp = rawReq.indexOf('&', eqSign);
                int space = rawReq.indexOf(' ', eqSign);
                ampOrSpace = amp >= 0 ? amp : space;
                if (space >= 0 && space < ampOrSpace) ampOrSpace = space;
            }
            if (eqSign >= 0 && ampOrSpace >= 0) {
                String paramName = rawReq.substring(qMark + 1, eqSign);
                insertionPoint = new StubAuditInsertionPoint(paramName, request, eqSign + 1, ampOrSpace);
            } else {
                insertionPoint = new StubAuditInsertionPoint("test_param", request, 0, 0);
            }
        }

        List<AuditIssue> allIssues = new ArrayList<>();
        try {
            if (checkType.equals("active-collab")) {
                Http http = new TestHttp(responseTemplates, responseDelays);
                StubCollaboratorClient collabClient = new StubCollaboratorClient();

                // Phase 1: doCheck sends payloads
                AuditResult doCheckResult = doActiveCollabCheck(
                    requestResponse, insertionPoint, http, collabClient);
                allIssues.addAll(doCheckResult.auditIssues());

                // Phase 2: simulate interactions and call handleInteraction
                // Only if doCheck actually generated collaborator payloads
                List<String> payloadIds = collabClient.getGeneratedPayloadIds();
                if (!interactionTypes.isEmpty() && !payloadIds.isEmpty()) {
                    String payloadId = payloadIds.get(0);
                    for (String intType : interactionTypes) {
                        InteractionType iType = InteractionType.valueOf(intType);
                        collabClient.addInteraction(payloadId, iType);
                    }
                    List<Interaction> interactions = collabClient.getAllInteractions();
                    for (Interaction interaction : interactions) {
                        AuditResult intResult = handleInteraction(
                            interaction, requestResponse, insertionPoint);
                        allIssues.addAll(intResult.auditIssues());
                    }
                }

            } else if (checkType.equals("active")) {
                Http http = new TestHttp(responseTemplates, responseDelays);
                AuditResult result = doActiveCheck(requestResponse, insertionPoint, http);
                allIssues.addAll(result.auditIssues());
            } else {
                AuditResult result = doPassiveCheck(requestResponse);
                allIssues.addAll(result.auditIssues());
            }
        } catch (Exception e) {
            System.out.println("RUNTIME_ERROR: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(2);
            return;
        }

        // Output results
        System.out.println("ISSUES_FOUND: " + allIssues.size());
        for (int i = 0; i < allIssues.size(); i++) {
            AuditIssue issue = allIssues.get(i);
            System.out.println("ISSUE[" + i + "].name: " + issue.name());
            System.out.println("ISSUE[" + i + "].severity: " + issue.severity());
            System.out.println("ISSUE[" + i + "].confidence: " + issue.confidence());
            System.out.println("ISSUE[" + i + "].detail: " + issue.detail());
            System.out.println("ISSUE[" + i + "].url: " + issue.baseUrl());
        }
    }

JAVA_HEADER

# Inject bambda code as methods
# All unused method stubs are added so the class always compiles
EMPTY_PASSIVE="    static AuditResult doPassiveCheck(HttpRequestResponse requestResponse) { return AuditResult.auditResult(); }"
EMPTY_ACTIVE="    static AuditResult doActiveCheck(HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint, Http http) { return AuditResult.auditResult(); }"
EMPTY_ACTIVE_COLLAB="    static AuditResult doActiveCollabCheck(HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint, Http http, CollaboratorClient collaboratorClient) { return AuditResult.auditResult(); }"
EMPTY_HANDLE_INTERACTION="    static AuditResult handleInteraction(Interaction interaction, HttpRequestResponse requestResponse, AuditInsertionPoint insertionPoint) { return AuditResult.auditResult(); }"

if [ "$CHECK_TYPE" = "active-collab" ]; then
    # doActiveCollabCheck with CollaboratorClient parameter
    cat >> "$TMP_DIR/BambdaTestRunner.java" << 'COLLAB_BRIDGE'

    static AuditResult doActiveCollabCheck(
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint,
        Http http,
        CollaboratorClient collaboratorClient
    ) {
COLLAB_BRIDGE
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "    }" >> "$TMP_DIR/BambdaTestRunner.java"

    # handleInteraction from companion .collab.java
    COLLAB_FILE="${BAMBDA_FILE%.java}.collab.java"
    if [ -f "$COLLAB_FILE" ]; then
        COLLAB_CODE=$(cat "$COLLAB_FILE")
        cat >> "$TMP_DIR/BambdaTestRunner.java" << 'INTERACTION_BRIDGE'

    static AuditResult handleInteraction(
        Interaction interaction,
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint
    ) {
INTERACTION_BRIDGE
        echo "$COLLAB_CODE" >> "$TMP_DIR/BambdaTestRunner.java"
        echo "    }" >> "$TMP_DIR/BambdaTestRunner.java"
    else
        echo "$EMPTY_HANDLE_INTERACTION" >> "$TMP_DIR/BambdaTestRunner.java"
    fi
    echo "$EMPTY_PASSIVE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_ACTIVE" >> "$TMP_DIR/BambdaTestRunner.java"

elif [ "$CHECK_TYPE" = "active" ]; then
    cat >> "$TMP_DIR/BambdaTestRunner.java" << 'ACTIVE_BRIDGE'
    private static CollaboratorClient collaboratorClient = null;

    static AuditResult doActiveCheck(
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint,
        Http http
    ) {
ACTIVE_BRIDGE
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "    }" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_PASSIVE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_ACTIVE_COLLAB" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_HANDLE_INTERACTION" >> "$TMP_DIR/BambdaTestRunner.java"
else
    cat >> "$TMP_DIR/BambdaTestRunner.java" << 'PASSIVE_BRIDGE'

    static AuditResult doPassiveCheck(HttpRequestResponse requestResponse) {
PASSIVE_BRIDGE
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "    }" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_ACTIVE" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_ACTIVE_COLLAB" >> "$TMP_DIR/BambdaTestRunner.java"
    echo "$EMPTY_HANDLE_INTERACTION" >> "$TMP_DIR/BambdaTestRunner.java"
fi

echo "}" >> "$TMP_DIR/BambdaTestRunner.java"

# ===== Compile =====
echo "Compiling test runner..."
CP=$(build_cp "$API_JAR" "$HARNESS_CLASSES")

if ! javac -cp "$CP" -d "$TMP_DIR" "$TMP_DIR/BambdaTestRunner.java" 2>&1; then
    echo "FAIL: Bambda compilation failed."
    exit 1
fi

# ===== Run =====
echo "Running Bambda..."
echo "---"

RUN_CP=$(build_cp "$API_JAR" "$HARNESS_CLASSES" "$TMP_DIR")

OUTPUT=$(java -cp "$RUN_CP" BambdaTestRunner "$TMP_DIR" "$CHECK_TYPE" "$SERVICE_URL" 2>&1)
EXIT_CODE=$?

echo "$OUTPUT"
echo "---"

if [ $EXIT_CODE -eq 2 ]; then
    echo "RESULT: RUNTIME ERROR"
    exit 2
fi

# ===== Check expectations =====
ISSUES_COUNT=$(echo "$OUTPUT" | grep "^ISSUES_FOUND:" | head -1 | cut -d' ' -f2)
PASS=true

if [ "$EXPECT_NO_ISSUES" = true ]; then
    if [ "$ISSUES_COUNT" != "0" ]; then
        echo "EXPECTATION FAILED: Expected no issues but found $ISSUES_COUNT"
        PASS=false
    fi
fi

if [ -n "$EXPECT_ISSUE" ]; then
    if ! echo "$OUTPUT" | grep -i "\.name:.*$EXPECT_ISSUE" > /dev/null 2>&1; then
        echo "EXPECTATION FAILED: Expected issue containing '$EXPECT_ISSUE' but none found"
        PASS=false
    fi
fi

if [ -n "$EXPECT_ISSUES" ]; then
    if [ "$ISSUES_COUNT" != "$EXPECT_ISSUES" ]; then
        echo "EXPECTATION FAILED: Expected $EXPECT_ISSUES issues but found $ISSUES_COUNT"
        PASS=false
    fi
fi

if [ -n "$EXPECT_SEVERITY" ]; then
    if ! echo "$OUTPUT" | grep -i "\.severity:.*$EXPECT_SEVERITY" > /dev/null 2>&1; then
        echo "EXPECTATION FAILED: Expected severity $EXPECT_SEVERITY but not found"
        PASS=false
    fi
fi

if [ -n "$EXPECT_CONFIDENCE" ]; then
    if ! echo "$OUTPUT" | grep -i "\.confidence:.*$EXPECT_CONFIDENCE" > /dev/null 2>&1; then
        echo "EXPECTATION FAILED: Expected confidence $EXPECT_CONFIDENCE but not found"
        PASS=false
    fi
fi

if [ "$PASS" = true ]; then
    echo "RESULT: PASS"
else
    echo "RESULT: FAIL"
    exit 1
fi
