import burp.api.montoya.utilities.*;
import burp.api.montoya.utilities.json.JsonUtils;
import burp.api.montoya.utilities.shell.ShellUtils;
import burp.api.montoya.utilities.rank.RankingUtils;

public class StubUtilities implements Utilities {
    private final StubRandomUtils randomUtils = new StubRandomUtils();
    private final StubBase64Utils base64Utils = new StubBase64Utils();
    private final StubByteUtils byteUtils = new StubByteUtils();
    private final StubCompressionUtils compressionUtils = new StubCompressionUtils();
    private final StubCryptoUtils cryptoUtils = new StubCryptoUtils();
    private final StubHtmlUtils htmlUtils = new StubHtmlUtils();
    private final StubNumberUtils numberUtils = new StubNumberUtils();
    private final StubStringUtils stringUtils = new StubStringUtils();
    private final StubUrlUtils urlUtils = new StubUrlUtils();
    private final StubJsonUtils jsonUtils = new StubJsonUtils();
    private final StubShellUtils shellUtils = new StubShellUtils();
    private final StubRankingUtils rankingUtils = new StubRankingUtils();

    @Override public RandomUtils randomUtils() { return randomUtils; }
    @Override public Base64Utils base64Utils() { return base64Utils; }
    @Override public ByteUtils byteUtils() { return byteUtils; }
    @Override public CompressionUtils compressionUtils() { return compressionUtils; }
    @Override public CryptoUtils cryptoUtils() { return cryptoUtils; }
    @Override public HtmlUtils htmlUtils() { return htmlUtils; }
    @Override public NumberUtils numberUtils() { return numberUtils; }
    @Override public StringUtils stringUtils() { return stringUtils; }
    @Override public URLUtils urlUtils() { return urlUtils; }
    @Override public JsonUtils jsonUtils() { return jsonUtils; }
    @Override public ShellUtils shellUtils() { return shellUtils; }
    @Override public RankingUtils rankingUtils() { return rankingUtils; }
}
