# Montoya API Quick Reference

## AuditIssue Factory Method

```java
AuditIssue.auditIssue(
    String name,                        // Issue title
    String detail,                      // Detailed description (HTML OK)
    String remediation,                 // Fix instructions
    String baseUrl,                     // URL where issue was found
    AuditIssueSeverity severity,        // HIGH, MEDIUM, LOW, INFORMATION, FALSE_POSITIVE
    AuditIssueConfidence confidence,    // CERTAIN, FIRM, TENTATIVE
    String background,                  // General background on this issue type
    String remediationBackground,       // General remediation guidance
    AuditIssueSeverity typicalSeverity, // Typical severity for this issue type
    HttpRequestResponse... evidence     // Request/response pairs as evidence
)
```

### Severity Levels
- `AuditIssueSeverity.HIGH`
- `AuditIssueSeverity.MEDIUM`
- `AuditIssueSeverity.LOW`
- `AuditIssueSeverity.INFORMATION`
- `AuditIssueSeverity.FALSE_POSITIVE`

### Confidence Levels
- `AuditIssueConfidence.CERTAIN`
- `AuditIssueConfidence.FIRM`
- `AuditIssueConfidence.TENTATIVE`

## HttpRequestResponse
```java
requestResponse.hasResponse()                    // boolean - ALWAYS check first
requestResponse.request()                        // HttpRequest
requestResponse.response()                       // HttpResponse
requestResponse.request().url()                  // String - full URL
requestResponse.request().httpService()          // HttpService
requestResponse.request().httpService().toString() // String - base URL (scheme://host:port)
requestResponse.timingData()                     // Optional<TimingData>
requestResponse.contains("search", false)        // boolean - search req+resp, case insensitive
```

## HttpRequest
```java
request.url()                                    // String
request.method()                                 // String (GET, POST, etc.)
request.path()                                   // String (with query)
request.pathWithoutQuery()                       // String
request.query()                                  // String
request.fileExtension()                          // String
request.headers()                                // List<HttpHeader>
request.header("Name")                           // HttpHeader or null
request.headerValue("Name")                      // String or null
request.hasHeader("Name")                        // boolean
request.hasHeader("Name", "Value")               // boolean
request.body()                                   // ByteArray
request.bodyToString()                           // String
request.parameters()                             // List<ParsedHttpParameter>
request.parameters(HttpParameterType.URL)        // List<ParsedHttpParameter> - filtered
request.parameter("name", HttpParameterType.URL) // ParsedHttpParameter or null
request.parameterValue("name")                   // String or null
request.hasParameter("name", type)               // boolean
request.contains("term", caseSensitive)          // boolean
request.contains(Pattern.compile("regex"))       // boolean
request.isInScope()                              // boolean
// Builders (return new HttpRequest):
request.withMethod("POST")
request.withPath("/new-path")
request.withBody("new body")
request.withAddedHeader("Name", "Value")
request.withRemovedHeader("Name")
request.withUpdatedHeader("Name", "Value")
request.withAddedParameters(HttpParameter.urlParameter("key", "val"))
request.withRemovedParameters(param)
request.withDefaultHeaders()
```

## HttpResponse
```java
response.statusCode()                            // short
response.reasonPhrase()                          // String
response.isStatusCodeClass(StatusCodeClass.CLASS_2XX_SUCCESS) // boolean
response.headers()                               // List<HttpHeader>
response.hasHeader("Name")                       // boolean
response.headerValue("Name")                     // String or null
response.body()                                  // ByteArray
response.bodyToString()                          // String
response.mimeType()                              // MimeType
response.cookies()                               // List<Cookie>
response.cookie("name")                          // Cookie or null (has .domain(), .path(), .value())
response.hasCookie("name")                       // boolean
response.cookieValue("name")                     // String or null
response.contains("term", caseSensitive)         // boolean
response.contains(Pattern.compile("regex"))      // boolean
response.keywordCounts("word1", "word2")         // List<KeywordCount> (.keyword(), .count())
response.attributes(AttributeType.STATUS_CODE)   // List<Attribute> (.type(), .value())
```

## ByteArray
```java
ByteArray.byteArray("string")                    // static factory
ByteArray.byteArray(bytes)                       // static factory
byteArray.toString()                             // String
byteArray.length()                               // int
byteArray.indexOf("search", false)               // int (-1 if not found)
byteArray.indexOf(Pattern.compile("regex"))      // int
byteArray.countMatches("term", false)            // int
byteArray.subArray(start, end)                   // ByteArray
byteArray.withAppended("more")                   // ByteArray
```

## Markers (Issue Highlighting)
```java
Marker.marker(startInclusive, endExclusive)      // Create a byte-range marker
Range.range(startInclusive, endExclusive)         // Create a range (used by Marker)

// Add response markers to evidence before passing to AuditIssue:
var pos = response.toByteArray().indexOf("finding", false);
var evidence = httpRequestResponse.withResponseMarkers(
    Marker.marker(pos, pos + "finding".length()));

// Add request markers:
var evidence = httpRequestResponse.withRequestMarkers(
    Marker.marker(pos, pos + payload.length()));
```

## Http (Active Checks)
```java
http.sendRequest(request)                        // HttpRequestResponse
http.sendRequest(request, httpMode)              // HttpRequestResponse
http.sendRequests(requestList)                   // List<HttpRequestResponse> (parallel)
```

## AuditInsertionPoint (Active Checks)
```java
insertionPoint.name()                            // String - e.g. "param_name"
insertionPoint.baseValue()                       // String - current value
insertionPoint.type()                            // AuditInsertionPointType
insertionPoint.buildHttpRequestWithPayload(ByteArray.byteArray("payload")) // HttpRequest
insertionPoint.issueHighlights(payload)          // List<Range> - for UI highlights
```

## Collaborator
```java
collaboratorClient.generatePayload()             // CollaboratorPayload
payload.toString()                               // The full payload string
payload.id()                                     // InteractionId
payload.server().get().address()                 // String - server address
collaboratorClient.getAllInteractions()           // List<Interaction>
collaboratorClient.getInteractions(filter)       // List<Interaction>
```

## SiteMap
```java
api().siteMap().issues()                             // List<AuditIssue> - all issues
api().siteMap().issues(SiteMapFilter.prefixFilter(url)) // List<AuditIssue> - filtered by URL prefix
api().siteMap().add(issue)                           // void - add an issue
api().siteMap().add(requestResponse)                 // void - add a request/response
```

## MontoyaApi (via api())
```java
api().utilities().randomUtils().randomString(8)  // random alphanumeric
api().utilities().base64Utils()                  // Base64Utils
api().utilities().urlUtils()                     // URLUtils
api().utilities().htmlUtils()                    // HtmlUtils
api().utilities().cryptoUtils()                  // CryptoUtils
api().utilities().jsonUtils()                    // JsonUtils
api().utilities().stringUtils()                  // StringUtils
api().collaborator()                             // Collaborator
api().http()                                     // Http
api().scope()                                    // Scope
api().siteMap()                                  // SiteMap
api().logging()                                  // Logging
```
