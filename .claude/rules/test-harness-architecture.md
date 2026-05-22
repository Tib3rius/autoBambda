---
paths:
  - "test-harness/**"
---

# Test Harness Architecture

The test harness (`test-harness/src/`) provides stub implementations of Montoya API interfaces:
- `StubObjectFactory` - Implements `MontoyaObjectFactory`, set as `ObjectFactoryLocator.FACTORY` to enable all static factory methods (`AuditResult.auditResult()`, `AuditIssue.auditIssue()`, `ByteArray.byteArray()`, `HttpParameter.urlParameter()`, etc.)
- `StubByteArray`, `StubHttpHeader`, `StubHttpService` - Core types
- `StubHttpRequest`, `StubHttpResponse` - Parse raw HTTP text into API objects
- `StubHttpRequestResponse` - Wraps request + response with optional timing data
- `StubAuditResult`, `StubAuditIssue` - Capture scan check output
- `StubAuditInsertionPoint` - For active check insertion point testing with context-aware payload encoding (URL, form-urlencoded, JSON, XML, cookie, header)
- `StubMontoyaApi`, `StubUtilities`, `StubRandomUtils` - For `api()` calls
- `StubBase64Utils`, `StubUrlUtils`, `StubHtmlUtils`, `StubCryptoUtils` - Encoding/decoding/hashing utilities
- `StubStringUtils`, `StubNumberUtils`, `StubByteUtils`, `StubCompressionUtils` - String/number/byte/compression utilities
- `StubCollaborator`, `StubCollaboratorClient`, `StubCollaboratorPayload`, `StubCollaboratorServer` - Faked Collaborator with in-memory interactions
- `StubInteraction`, `StubInteractionId` - Collaborator interaction types
- `StubCookie`, `StubParsedHttpParameter` - Cookie and parameter parsing
- `StubHttpParameter` - Implements `HttpParameter` for factory methods (`urlParameter()`, `bodyParameter()`, `cookieParameter()`)
- `StubSiteMap` - In-memory issue store for dedup testing, supports `issues()` and `issues(SiteMapFilter)` queries
- `StubSiteMapFilter` - Prefix-based filter used by `SiteMapFilter.prefixFilter()`
- `StubTimingData` - Simulated response timing
- `StubKeywordCount`, `StubAttribute` - Response analysis

**Utilities that work:**
- `api().utilities().randomUtils()` - Random string generation
- `api().utilities().base64Utils()` - Base64 encode/decode with URL and NO_PADDING options
- `api().utilities().urlUtils()` - URL encode/decode
- `api().utilities().htmlUtils()` - HTML entity encode/decode
- `api().utilities().cryptoUtils()` - Message digest (MD5, SHA-1/256/384/512, SHA3)
- `api().utilities().stringUtils()` - ASCII to hex and hex to ASCII
- `api().utilities().numberUtils()` - Base conversions (binary/octal/decimal/hex)
- `api().utilities().byteUtils()` - Byte array search, count, conversion
- `api().utilities().compressionUtils()` - GZIP and DEFLATE compress/decompress
- `api().utilities().jsonUtils()` - JSON read/add/update/remove with dotted-path navigation, isValidJson

**SiteMap support:**
- `api().siteMap()` - In-memory site map with issue storage for dedup testing
- `api().siteMap().issues(SiteMapFilter.prefixFilter(url))` - Query issues by URL prefix
- `api().siteMap().add(issue)` - Add issues for dedup test pre-population

**Collaborator support (faked):**
- `api().collaborator().createClient()` - Returns `StubCollaboratorClient`
- `collaboratorClient.generatePayload()` - Returns fake payload with random subdomain
- `collaboratorClient.getAllInteractions()` / `getInteractions(filter)` - Returns queued interactions
- `collaboratorClient.addInteraction(payloadId, type)` - Queue simulated interactions for testing
- Payloads use `fake-collab.burpcollaborator.net` as server address
- `test-bambda.sh` supports `active-collab` type: injects `StubCollaboratorClient` into `doCheck`, uses `--interaction <DNS|HTTP|SMTP>` to simulate interactions and invoke `handleInteraction` from companion `.collab.java` files

**Request builder methods that work:**
- `withMethod()`, `withPath()`, `withBody()` - Rebuild the request with new method/path/body
- `withAddedHeader()`, `withRemovedHeader()`, `withUpdatedHeader()` - Header modification
- `withAddedParameters()`, `withRemovedParameters()`, `withUpdatedParameters()` - URL, body (form-urlencoded), and cookie parameter modification
- `withService()` - Change the HTTP service

**Insertion point encoding (matches Burp behavior):**
- URL query params → URL-encoding (spaces to `%20`, preserves `%`, `@`, `:` etc.)
- Form-urlencoded body (`application/x-www-form-urlencoded`) → URL-encoding
- JSON body (`application/json`) → JSON string escaping (`"` → `\"`, `\n` → `\\n`, control chars → `\uXXXX`)
- XML body (`text/xml`, `application/xml`) → XML entity encoding (`<` → `&lt;`, `&` → `&amp;`, etc.)
- Cookie header values → URL-encoding
- Other headers → CRLF stripping only
- Multipart / unknown body → no encoding
- `issueHighlights()` returns byte ranges for the encoded payload in the built request

**Request builder methods that are no-ops (return `this` unchanged):**
- `withMarkers()`, `withDefaultHeaders()`, `withTransformationApplied()` - Not implemented

**MIME type detection:**
- `statedMimeType()` and `mimeType()` parse the Content-Type header (HTML, JSON, XML, SCRIPT, IMAGE_*, etc.)
- `inferredMimeType()` returns UNRECOGNIZED (no body content sniffing)

**Remaining limitations:**
- `shellUtils()`, `rankingUtils()` still throw UnsupportedOperationException
- Collaborator interactions are in-memory only (no real DNS/HTTP callbacks)
- For final validation, always test in Burp Suite Professional
- See `LIMITATIONS_TODO.md` for comprehensive list with status tracking
