#!/bin/bash
# Runs all harness tests. Exit code 0 if all pass, 1 if any fail.

set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

PASS=0
FAIL=0

run_test() {
    local name="$1"
    shift
    echo -n "  $name ... "
    if OUTPUT=$(bash test-bambda.sh "$@" 2>&1); then
        echo "PASS"
        PASS=$((PASS + 1))
    else
        echo "FAIL"
        echo "$OUTPUT" | tail -5
        FAIL=$((FAIL + 1))
    fi
}

REQ="test-harness/samples/request-basic.txt"
TDIR="test-harness/tests"
DATA="$TDIR/data"

echo "Running harness tests..."
echo ""

echo "Response Queue"
run_test "different status codes -> issue" \
    "$TDIR/test-response-queue.java" active "$REQ" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-200.txt" --active-response "$DATA/resp-403.txt" \
    --expect-issue "Status Diff"

run_test "same status codes -> no issue" \
    "$TDIR/test-response-queue.java" active "$REQ" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-200.txt" --active-response "$DATA/resp-200.txt" \
    --expect-no-issues

echo ""
echo "Keywords & Attributes"
run_test "error keywords found -> issue" \
    "$TDIR/test-keywords-attributes.java" passive "$REQ" "$DATA/resp-errors.txt" \
    --expect-issue "Errors Detected"

run_test "clean response -> no issue" \
    "$TDIR/test-keywords-attributes.java" passive "$REQ" "$DATA/resp-200.txt" \
    --expect-no-issues

echo ""
echo "Template Placeholders"
run_test "TRACE echoed via {{request}}" \
    "$TDIR/test-template-request-echo.java" active "$REQ" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-trace-echo.txt" \
    --expect-issue "TRACE Echoed"

run_test "all 6 placeholder types resolved" \
    "$TDIR/test-template-all-placeholders.java" active "$DATA/req-with-path.txt" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-placeholder-echo.txt" \
    --expect-issue "All Placeholders Resolved"

echo ""
echo "Cookie Parsing"
run_test "insecure cookie -> issue" \
    "$TDIR/test-cookie-security-flags.java" passive "$REQ" "$DATA/resp-insecure-cookie.txt" \
    --expect-issue "Missing Security Attributes"

run_test "secure cookie -> no issue" \
    "$TDIR/test-cookie-security-flags.java" passive "$REQ" "$DATA/resp-secure-cookie.txt" \
    --expect-no-issues

run_test "domain + path + value parsed" \
    "$TDIR/test-cookie-details.java" passive "$REQ" "$DATA/resp-cookie-details.txt" \
    --expect-issue "All Parsed Correctly"

echo ""
echo "Parameter Parsing"
run_test "sensitive param in URL -> issue" \
    "$TDIR/test-url-parameter-parsing.java" passive "$DATA/req-with-sensitive-params.txt" "$DATA/resp-200.txt" \
    --expect-issue "Sensitive Data in URL"

run_test "no sensitive params -> no issue" \
    "$TDIR/test-url-parameter-parsing.java" passive "$DATA/req-no-sensitive-params.txt" "$DATA/resp-200.txt" \
    --expect-no-issues

run_test "body params + cookie params parsed" \
    "$TDIR/test-body-cookie-params.java" passive "$DATA/req-post-with-body.txt" "$DATA/resp-200.txt" \
    --expect-issue "All Parsed Correctly"

echo ""
echo "Timing Data"
run_test "5s delay -> issue" \
    "$TDIR/test-timing-data.java" active "$REQ" "$DATA/resp-200.txt" \
    --response-delay 100 --active-response "$DATA/resp-200.txt" \
    --response-delay 5000 --active-response "$DATA/resp-200.txt" \
    --expect-issue "Significant Delay"

run_test "similar timing -> no issue" \
    "$TDIR/test-timing-data.java" active "$REQ" "$DATA/resp-200.txt" \
    --response-delay 100 --active-response "$DATA/resp-200.txt" \
    --response-delay 150 --active-response "$DATA/resp-200.txt" \
    --expect-no-issues

echo ""
echo "ByteArray Search Methods"
run_test "indexOf, countMatches, subArray, regex" \
    "$TDIR/test-bytearray-search.java" passive "$REQ" "$DATA/resp-with-markers.txt" \
    --expect-issue "All Search Methods Work"

echo ""
echo "Response Attributes (all types)"
run_test "LINE_COUNT, WORD_COUNT, PAGE_TITLE, etc." \
    "$TDIR/test-all-attributes.java" passive "$REQ" "$DATA/resp-with-title.txt" \
    --expect-issue "All Types Computed"

echo ""
echo "StatusCodeClass & Regex Contains"
run_test "isStatusCodeClass + contains(Pattern)" \
    "$TDIR/test-statusclass-regex.java" passive "$REQ" "$DATA/resp-with-markers.txt" \
    --expect-issue "All Checks Passed"

echo ""
echo "Response Queue Exhaustion"
run_test "single response reused for 3 requests" \
    "$TDIR/test-queue-exhaustion.java" active "$REQ" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-200.txt" \
    --expect-issue "Last Response Reused"

echo ""
echo "Request Path Methods"
run_test "path, pathWithoutQuery, query, fileExtension, url" \
    "$TDIR/test-request-path-methods.java" passive "$DATA/req-with-path.txt" "$DATA/resp-200.txt" \
    --expect-issue "All Methods Correct"

echo ""
echo "JSON Utils"
run_test "isValidJson, read, add, update, remove" \
    "$TDIR/test-json-utils.java" passive "$REQ" "$DATA/resp-200.txt" \
    --expect-issue "JSON Utils All Tests Passed"

echo ""
echo "Parameter Modification"
run_test "remove, add, update, chain all work" \
    "$TDIR/test-param-modification.java" passive "$DATA/req-multi-params.txt" "$DATA/resp-200.txt" \
    --expect-issue "Parameter Modification Working"

echo ""
echo "Content Type Parsing"
run_test "JSON content type detected" \
    "$TDIR/test-content-type.java" passive "$DATA/req-content-type-json.txt" "$DATA/resp-200.txt" \
    --expect-issue "ContentType JSON"

run_test "URL_ENCODED content type detected" \
    "$TDIR/test-content-type.java" passive "$DATA/req-post-with-body.txt" "$DATA/resp-200.txt" \
    --expect-issue "ContentType URL_ENCODED"

run_test "NONE content type for GET" \
    "$TDIR/test-content-type.java" passive "$REQ" "$DATA/resp-200.txt" \
    --expect-issue "ContentType NONE"

echo ""
echo "CLI Flags"
run_test "--expect-issues N" \
    "$TDIR/test-response-queue.java" active "$REQ" "$DATA/resp-200.txt" \
    --active-response "$DATA/resp-200.txt" --active-response "$DATA/resp-403.txt" \
    --expect-issues 1

run_test "--expect-severity" \
    "$TDIR/test-cookie-security-flags.java" passive "$REQ" "$DATA/resp-insecure-cookie.txt" \
    --expect-severity MEDIUM

run_test "--expect-confidence" \
    "$TDIR/test-timing-data.java" active "$REQ" "$DATA/resp-200.txt" \
    --response-delay 100 --active-response "$DATA/resp-200.txt" \
    --response-delay 5000 --active-response "$DATA/resp-200.txt" \
    --expect-confidence TENTATIVE

run_test "--service override" \
    "$TDIR/test-request-path-methods.java" passive "$DATA/req-with-path.txt" "$DATA/resp-200.txt" \
    --service "https://secure.example.com:8443" \
    --expect-issue "All Methods Correct"

echo ""
echo "================================"
echo "Results: $PASS passed, $FAIL failed"
if [ $FAIL -gt 0 ]; then
    exit 1
fi
