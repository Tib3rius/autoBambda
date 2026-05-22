import burp.api.montoya.utilities.rank.RankingUtils;
import burp.api.montoya.utilities.rank.RankedHttpRequestResponse;
import burp.api.montoya.utilities.rank.RankingAlgorithm;
import burp.api.montoya.http.message.HttpRequestResponse;
import java.util.*;

public class StubRankingUtils implements RankingUtils {
    private static final String ERR = "rankingUtils() not implemented in test harness";
    @Override public List<RankedHttpRequestResponse> rank(Collection<HttpRequestResponse> rr) { throw new UnsupportedOperationException(ERR); }
    @Override public List<RankedHttpRequestResponse> rank(Collection<HttpRequestResponse> rr, RankingAlgorithm alg) { throw new UnsupportedOperationException(ERR); }
}
