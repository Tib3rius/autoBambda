import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.scanner.audit.issues.AuditIssue;
import burp.api.montoya.sitemap.SiteMap;
import burp.api.montoya.sitemap.SiteMapFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class StubSiteMap implements SiteMap {
    private final List<AuditIssue> issueStore = new ArrayList<>();

    public void addIssue(AuditIssue issue) { issueStore.add(issue); }
    public void clearIssues() { issueStore.clear(); }

    @Override public List<AuditIssue> issues() { return new ArrayList<>(issueStore); }

    @Override public List<AuditIssue> issues(SiteMapFilter filter) {
        if (filter instanceof StubSiteMapFilter) {
            String prefix = ((StubSiteMapFilter) filter).prefix();
            return issueStore.stream()
                .filter(i -> i.baseUrl() != null && i.baseUrl().startsWith(prefix))
                .collect(Collectors.toList());
        }
        return issues();
    }

    @Override public List<HttpRequestResponse> requestResponses() { return new ArrayList<>(); }
    @Override public List<HttpRequestResponse> requestResponses(SiteMapFilter filter) { return new ArrayList<>(); }
    @Override public void add(HttpRequestResponse requestResponse) { }
    @Override public void add(AuditIssue issue) { issueStore.add(issue); }
}
