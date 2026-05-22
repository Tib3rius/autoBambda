import burp.api.montoya.utilities.*;

public class StubHtmlUtils implements HtmlUtils {
    @Override public String encode(String html) {
        if (html == null) return null;
        return html.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\"", "&quot;").replace("'", "&#39;");
    }
    @Override public String encode(String html, HtmlEncoding encoding) { return encode(html); }
    @Override public String decode(String encoded) {
        if (encoded == null) return null;
        return encoded.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                      .replace("&#39;", "'").replace("&amp;", "&");
    }
}
