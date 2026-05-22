#!/bin/bash
# Validates a Bambda custom scan check by wrapping it in a Java class
# and compiling against the Montoya API JAR.
#
# Usage: bash validate.sh <bambda-file> [passive|active|active-collab]
#   passive (default) - Wraps as a passive scan check
#   active            - Wraps as an active scan check
#   active-collab     - Wraps as an active scan check with CollaboratorClient
#
# This catches syntax errors, type mismatches, and missing methods.
# It does NOT test runtime behavior - for that, load into Burp Suite.

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
API_JAR="$SCRIPT_DIR/montoya-api-2026.4.jar"
TMP_DIR=$(mktemp -d)

cleanup() {
    rm -rf "$TMP_DIR"
}
trap cleanup EXIT

if [ -z "$1" ]; then
    echo "Usage: bash validate.sh <bambda-file> [passive|active|active-collab]"
    echo ""
    echo "  passive (default) - Validates as a passive scan check"
    echo "  active            - Validates as an active scan check"
    echo "  active-collab     - Validates as an active scan check with CollaboratorClient"
    exit 1
fi

BAMBDA_FILE="$1"
CHECK_TYPE="${2:-passive}"

if [ ! -f "$BAMBDA_FILE" ]; then
    echo "Error: File not found: $BAMBDA_FILE"
    exit 1
fi

if [ ! -f "$API_JAR" ]; then
    echo "Error: Montoya API JAR not found: $API_JAR"
    echo "Download from: https://repo1.maven.org/maven2/net/portswigger/burp/extensions/montoya-api/2026.4/montoya-api-2026.4.jar"
    exit 1
fi

BAMBDA_CODE=$(cat "$BAMBDA_FILE")

# Common imports used by all wrapper types
IMPORTS='import burp.api.montoya.*;
import burp.api.montoya.core.*;
import burp.api.montoya.http.*;
import burp.api.montoya.http.message.*;
import burp.api.montoya.http.message.requests.*;
import burp.api.montoya.http.message.responses.*;
import burp.api.montoya.http.message.params.*;
import burp.api.montoya.http.message.responses.analysis.*;
import burp.api.montoya.scanner.*;
import burp.api.montoya.scanner.audit.*;
import burp.api.montoya.scanner.audit.issues.*;
import burp.api.montoya.scanner.audit.insertionpoint.*;
import burp.api.montoya.scanner.scancheck.*;
import burp.api.montoya.collaborator.*;
import burp.api.montoya.sitemap.*;
import burp.api.montoya.utilities.*;
import java.util.*;
import java.util.regex.*;
import java.math.*;
import java.nio.charset.*;
import java.security.*;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.*;'

if [ "$CHECK_TYPE" = "active-collab" ]; then
    cat > "$TMP_DIR/BambdaWrapper.java" << HEADER
$IMPORTS

public class BambdaWrapper {
    private MontoyaApi _api;

    private MontoyaApi api() { return _api; }

    public AuditResult doCheck(
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint,
        Http http,
        CollaboratorClient collaboratorClient
    ) {
HEADER
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaWrapper.java"
    echo "    }" >> "$TMP_DIR/BambdaWrapper.java"

    # Check for companion .collab.java file
    COLLAB_FILE="${BAMBDA_FILE%.java}.collab.java"
    if [ -f "$COLLAB_FILE" ]; then
        COLLAB_CODE=$(cat "$COLLAB_FILE")
        cat >> "$TMP_DIR/BambdaWrapper.java" << 'BRIDGE'

    public AuditResult handleInteraction(
        Interaction interaction,
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint
    ) {
BRIDGE
        echo "$COLLAB_CODE" >> "$TMP_DIR/BambdaWrapper.java"
        echo "    }" >> "$TMP_DIR/BambdaWrapper.java"
    fi

    echo "}" >> "$TMP_DIR/BambdaWrapper.java"

elif [ "$CHECK_TYPE" = "active" ]; then
    cat > "$TMP_DIR/BambdaWrapper.java" << HEADER
$IMPORTS

public class BambdaWrapper {
    private MontoyaApi _api;
    private CollaboratorClient collaboratorClient;

    private MontoyaApi api() { return _api; }

    public AuditResult doCheck(
        HttpRequestResponse requestResponse,
        AuditInsertionPoint insertionPoint,
        Http http
    ) {
HEADER
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaWrapper.java"
    cat >> "$TMP_DIR/BambdaWrapper.java" << 'FOOTER'
    }
}
FOOTER
else
    cat > "$TMP_DIR/BambdaWrapper.java" << HEADER
$IMPORTS

public class BambdaWrapper {
    private MontoyaApi _api;

    private MontoyaApi api() { return _api; }

    public AuditResult doCheck(HttpRequestResponse requestResponse) {
HEADER
    echo "$BAMBDA_CODE" >> "$TMP_DIR/BambdaWrapper.java"
    cat >> "$TMP_DIR/BambdaWrapper.java" << 'FOOTER'
    }
}
FOOTER
fi

echo "Validating $CHECK_TYPE Bambda: $BAMBDA_FILE"
if [ "$CHECK_TYPE" = "active-collab" ]; then
    COLLAB_FILE="${BAMBDA_FILE%.java}.collab.java"
    if [ -f "$COLLAB_FILE" ]; then
        echo "  + Collaborator handler: $COLLAB_FILE"
    else
        echo "  (no companion .collab.java found - only doCheck will be validated)"
    fi
fi
echo "---"

JAR_CP="$API_JAR"
if command -v cygpath &>/dev/null; then JAR_CP="$(cygpath -w "$API_JAR")"; fi

if javac -cp "$JAR_CP" -d "$TMP_DIR" "$TMP_DIR/BambdaWrapper.java" 2>&1; then
    echo "---"
    echo "PASS: Bambda compiles successfully."
else
    echo "---"
    echo "FAIL: Compilation errors found (see above)."
    exit 1
fi
