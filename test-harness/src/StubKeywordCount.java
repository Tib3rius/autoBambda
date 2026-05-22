import burp.api.montoya.http.message.responses.analysis.KeywordCount;

public class StubKeywordCount implements KeywordCount {
    private final String keyword;
    private final int count;

    public StubKeywordCount(String keyword, int count) {
        this.keyword = keyword;
        this.count = count;
    }

    @Override public String keyword() { return keyword; }
    @Override public int count() { return count; }
}
