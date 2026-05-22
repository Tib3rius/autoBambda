import burp.api.montoya.sitemap.SiteMapFilter;
import burp.api.montoya.sitemap.SiteMapNode;

public class StubSiteMapFilter implements SiteMapFilter {
    private final String prefix;
    public StubSiteMapFilter(String prefix) { this.prefix = prefix; }
    public String prefix() { return prefix; }
    @Override public boolean matches(SiteMapNode node) { return true; }
}
