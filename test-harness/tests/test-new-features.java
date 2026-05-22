/**
 * Test bambda exercising all new test harness features:
 * - MIME type detection from Content-Type header
 * - Base64 encode/decode utilities
 * - URL encode/decode utilities
 * - HTML encode/decode utilities
 * - Crypto digest utilities (SHA-256)
 * - String utilities (ASCII <-> hex)
 * - Number utilities (decimal <-> hex)
 * - Byte utilities (indexOf, countMatches)
 * - Compression utilities (GZIP compress/decompress)
 * - Collaborator payload generation
 *
 * This is NOT a real scan check — it's a feature verification bambda.
 * Run with: bash test-bambda.sh test-harness/tests/test-new-features.java passive req.txt resp.txt --expect-issue "All Features Working"
 */
if (!requestResponse.hasResponse()) {
    return AuditResult.auditResult();
}

var issues = new ArrayList<AuditIssue>();
var url = requestResponse.request().url();
var errors = new ArrayList<String>();

// ===== 1. MIME Type Detection =====
var mimeType = requestResponse.response().mimeType();
var statedMime = requestResponse.response().statedMimeType();
// For a text/html response, both should return HTML
if (statedMime.name().equals("UNRECOGNIZED") && requestResponse.response().headerValue("Content-Type") != null) {
    errors.add("MIME: statedMimeType() returned UNRECOGNIZED for Content-Type: "
        + requestResponse.response().headerValue("Content-Type"));
}

// ===== 2. Base64 Utils =====
try {
    var b64 = api().utilities().base64Utils();
    var encoded = b64.encodeToString("Hello, Bambda!");
    var decoded = b64.decode(encoded);
    if (!decoded.toString().equals("Hello, Bambda!")) {
        errors.add("Base64: roundtrip failed — got '" + decoded.toString() + "'");
    }
    // URL-safe encoding
    var urlEncoded = b64.encodeToString("test?data=yes&more=true",
        burp.api.montoya.utilities.Base64EncodingOptions.URL,
        burp.api.montoya.utilities.Base64EncodingOptions.NO_PADDING);
    if (urlEncoded.contains("+") || urlEncoded.contains("/") || urlEncoded.contains("=")) {
        errors.add("Base64: URL-safe encoding contains +, /, or = — got '" + urlEncoded + "'");
    }
} catch (Exception e) {
    errors.add("Base64: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 3. URL Utils =====
try {
    var urlUtils = api().utilities().urlUtils();
    var encoded = urlUtils.encode("hello world&foo=bar");
    if (!encoded.contains("+") && !encoded.contains("%20")) {
        errors.add("URL: encode didn't encode space — got '" + encoded + "'");
    }
    var decoded = urlUtils.decode(encoded);
    if (!decoded.equals("hello world&foo=bar")) {
        errors.add("URL: roundtrip failed — got '" + decoded + "'");
    }
} catch (Exception e) {
    errors.add("URL: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 4. HTML Utils =====
try {
    var htmlUtils = api().utilities().htmlUtils();
    var encoded = htmlUtils.encode("<script>alert('xss')</script>");
    if (!encoded.contains("&lt;") || !encoded.contains("&gt;")) {
        errors.add("HTML: encode didn't escape < > — got '" + encoded + "'");
    }
    if (encoded.contains("<script>")) {
        errors.add("HTML: encode left raw <script> tag");
    }
    var decoded = htmlUtils.decode(encoded);
    if (!decoded.equals("<script>alert('xss')</script>")) {
        errors.add("HTML: roundtrip failed — got '" + decoded + "'");
    }
} catch (Exception e) {
    errors.add("HTML: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 5. Crypto Utils =====
try {
    var crypto = api().utilities().cryptoUtils();
    var input = ByteArray.byteArray("test");
    var sha256 = crypto.generateDigest(input, burp.api.montoya.utilities.DigestAlgorithm.SHA_256);
    // SHA-256 of "test" = 9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08
    if (sha256.length() != 32) {
        errors.add("Crypto: SHA-256 digest length is " + sha256.length() + " (expected 32)");
    }
    var md5 = crypto.generateDigest(input, burp.api.montoya.utilities.DigestAlgorithm.MD5);
    if (md5.length() != 16) {
        errors.add("Crypto: MD5 digest length is " + md5.length() + " (expected 16)");
    }
} catch (Exception e) {
    errors.add("Crypto: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 6. String Utils =====
try {
    var strUtils = api().utilities().stringUtils();
    var hex = strUtils.convertAsciiToHexString("AB");
    if (!hex.equals("4142")) {
        errors.add("String: ASCII->hex of 'AB' expected '4142' got '" + hex + "'");
    }
    var ascii = strUtils.convertHexStringToAscii("4142");
    if (!ascii.equals("AB")) {
        errors.add("String: hex->ASCII of '4142' expected 'AB' got '" + ascii + "'");
    }
} catch (Exception e) {
    errors.add("String: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 7. Number Utils =====
try {
    var numUtils = api().utilities().numberUtils();
    var hex = numUtils.convertDecimalToHex("255");
    if (!hex.equals("ff")) {
        errors.add("Number: decimal->hex of 255 expected 'ff' got '" + hex + "'");
    }
    var dec = numUtils.convertHexToDecimal("ff");
    if (!dec.equals("255")) {
        errors.add("Number: hex->decimal of ff expected '255' got '" + dec + "'");
    }
    var bin = numUtils.convertDecimalToBinary("10");
    if (!bin.equals("1010")) {
        errors.add("Number: decimal->binary of 10 expected '1010' got '" + bin + "'");
    }
} catch (Exception e) {
    errors.add("Number: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 8. Byte Utils =====
try {
    var byteUtils = api().utilities().byteUtils();
    var data = "Hello World Hello".getBytes();
    var idx = byteUtils.indexOf(data, "World".getBytes());
    if (idx != 6) {
        errors.add("Byte: indexOf 'World' expected 6 got " + idx);
    }
    var count = byteUtils.countMatches(data, "Hello".getBytes());
    if (count != 2) {
        errors.add("Byte: countMatches 'Hello' expected 2 got " + count);
    }
    // Case-insensitive search
    var idxCI = byteUtils.indexOf(data, "world".getBytes(), false);
    if (idxCI != 6) {
        errors.add("Byte: case-insensitive indexOf 'world' expected 6 got " + idxCI);
    }
    var str = byteUtils.convertToString(new byte[]{72, 105});
    if (!str.equals("Hi")) {
        errors.add("Byte: convertToString expected 'Hi' got '" + str + "'");
    }
} catch (Exception e) {
    errors.add("Byte: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 9. Compression Utils =====
try {
    var comp = api().utilities().compressionUtils();
    // Use a repetitive string long enough that GZIP actually compresses it
    var sb = new StringBuilder();
    for (int i = 0; i < 20; i++) sb.append("This is repetitive test data for GZIP compression. ");
    var original = ByteArray.byteArray(sb.toString());
    var compressed = comp.compress(original, burp.api.montoya.utilities.CompressionType.GZIP);
    // Verify roundtrip works (size comparison is unreliable for small inputs)
    var decompressed = comp.decompress(compressed, burp.api.montoya.utilities.CompressionType.GZIP);
    if (!decompressed.toString().equals(original.toString())) {
        errors.add("Compression: GZIP roundtrip failed — decompressed doesn't match original");
    }
    if (compressed.length() >= original.length()) {
        errors.add("Compression: GZIP compressed size " + compressed.length()
            + " >= original " + original.length() + " (expected compression)");
    }
} catch (Exception e) {
    errors.add("Compression: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== 10. Collaborator =====
try {
    var collab = api().collaborator().createClient();
    var payload = collab.generatePayload();
    var payloadStr = payload.toString();
    if (!payloadStr.contains("fake-collab.burpcollaborator.net")) {
        errors.add("Collaborator: payload doesn't contain expected domain — got '" + payloadStr + "'");
    }
    var id = payload.id();
    if (id == null || id.toString().isEmpty()) {
        errors.add("Collaborator: payload ID is null or empty");
    }
    var server = payload.server();
    if (server.isEmpty()) {
        errors.add("Collaborator: server() returned empty Optional");
    } else if (!server.get().address().contains("burpcollaborator")) {
        errors.add("Collaborator: server address unexpected — got '" + server.get().address() + "'");
    }
    // Test interactions (should be empty initially)
    var interactions = collab.getAllInteractions();
    if (!interactions.isEmpty()) {
        errors.add("Collaborator: getAllInteractions() should be empty initially, got " + interactions.size());
    }
} catch (Exception e) {
    errors.add("Collaborator: threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
}

// ===== Report Results =====
if (errors.isEmpty()) {
    issues.add(AuditIssue.auditIssue(
        "All Features Working",
        "All 10 new test harness features passed verification: MIME type detection, "
            + "Base64, URL, HTML, Crypto, String, Number, Byte, Compression utilities, "
            + "and Collaborator support.",
        "No remediation needed — this is a test verification bambda.",
        url, AuditIssueSeverity.INFORMATION, AuditIssueConfidence.CERTAIN,
        "Test harness feature verification passed.",
        "N/A", AuditIssueSeverity.INFORMATION, requestResponse));
} else {
    var errorList = String.join("<br>", errors);
    issues.add(AuditIssue.auditIssue(
        "Feature Test FAILED (" + errors.size() + " errors)",
        "The following feature tests failed:<br><br>" + errorList,
        "Fix the failing test harness features.",
        url, AuditIssueSeverity.HIGH, AuditIssueConfidence.CERTAIN,
        "Test harness feature verification.",
        "N/A", AuditIssueSeverity.HIGH, requestResponse));
}

return AuditResult.auditResult(issues.toArray(new AuditIssue[0]));
