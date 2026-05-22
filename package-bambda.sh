#!/bin/bash
# Packages a raw Java Bambda snippet into a .bambda YAML file
# ready for import into Burp Suite Professional.
#
# Usage: bash package-bambda.sh <java-file> <name> <function-type> [output-dir]
#
# Arguments:
#   java-file      Path to raw Java snippet (e.g. bambdas/my-check.java)
#   name           Human-readable check name (e.g. "Missing CSP Header")
#   function-type  One of: passive-request, passive-host, active-request,
#                  active-host, active-insertion-point
#   output-dir     Output directory (default: bambdas/packaged)
#
# Examples:
#   bash package-bambda.sh bambdas/csp-check.java "Missing CSP Header" passive-request
#   bash package-bambda.sh bambdas/cors.java "CORS Misconfiguration" active-request

set -e

if [ "$#" -lt 3 ]; then
    echo "Usage: bash package-bambda.sh <java-file> <name> <function-type> [output-dir]"
    echo ""
    echo "Function types:"
    echo "  passive-request          SCAN_CHECK_PASSIVE_PER_REQUEST"
    echo "  passive-host             SCAN_CHECK_PASSIVE_PER_HOST"
    echo "  active-request           SCAN_CHECK_ACTIVE_PER_REQUEST"
    echo "  active-host              SCAN_CHECK_ACTIVE_PER_HOST"
    echo "  active-insertion-point   SCAN_CHECK_ACTIVE_PER_INSERTION_POINT"
    exit 1
fi

JAVA_FILE="$1"
NAME="$2"
FUNC_TYPE="$3"
OUTPUT_DIR="${4:-bambdas/packaged}"

if [ ! -f "$JAVA_FILE" ]; then
    echo "Error: File not found: $JAVA_FILE"
    exit 1
fi

# Map short function type to YAML value
case "$FUNC_TYPE" in
    passive-request)         FUNCTION="SCAN_CHECK_PASSIVE_PER_REQUEST" ;;
    passive-host)            FUNCTION="SCAN_CHECK_PASSIVE_PER_HOST" ;;
    active-request)          FUNCTION="SCAN_CHECK_ACTIVE_PER_REQUEST" ;;
    active-host)             FUNCTION="SCAN_CHECK_ACTIVE_PER_HOST" ;;
    active-insertion-point)  FUNCTION="SCAN_CHECK_ACTIVE_PER_INSERTION_POINT" ;;
    *)
        echo "Error: Unknown function type: $FUNC_TYPE"
        echo "Valid types: passive-request, passive-host, active-request, active-host, active-insertion-point"
        exit 1
        ;;
esac

# Generate UUID
if command -v uuidgen &>/dev/null; then
    UUID=$(uuidgen | tr '[:upper:]' '[:lower:]')
elif command -v python3 &>/dev/null; then
    UUID=$(python3 -c "import uuid; print(uuid.uuid4())")
elif command -v python &>/dev/null; then
    UUID=$(python -c "import uuid; print(uuid.uuid4())")
else
    echo "Error: No UUID generator found (need uuidgen or python3)"
    exit 1
fi

# Derive output filename from input
BASENAME=$(basename "$JAVA_FILE" .java)
mkdir -p "$OUTPUT_DIR"
OUTPUT_FILE="$OUTPUT_DIR/$BASENAME.bambda"

# Read Java source and indent 2 spaces for YAML literal block
JAVA_SOURCE=$(sed 's/^/  /' "$JAVA_FILE")

# Write .bambda YAML file
cat > "$OUTPUT_FILE" << EOF
id: $UUID
name: "$NAME"
function: $FUNCTION
location: SCANNER
source: |
  /** @author Tib3rius **/
$JAVA_SOURCE
EOF

# Check for companion .collab.java and append additionalSources
COLLAB_FILE="${JAVA_FILE%.java}.collab.java"
if [ -f "$COLLAB_FILE" ]; then
    COLLAB_SOURCE=$(sed 's/^/      /' "$COLLAB_FILE")
    cat >> "$OUTPUT_FILE" << EOF
additionalSources:
    collaborator: |
      /** @author Tib3rius **/
$COLLAB_SOURCE
EOF
    echo "  + collaborator handler: $COLLAB_FILE"
fi

echo "Packaged: $OUTPUT_FILE"
echo "  id: $UUID"
echo "  name: $NAME"
echo "  function: $FUNCTION"
