import burp.api.montoya.utilities.RandomUtils;

import java.security.SecureRandom;

public class StubRandomUtils implements RandomUtils {
    private static final String ALPHANUM = "abcdefghijklmnopqrstuvwxyz0123456789";
    private final SecureRandom random = new SecureRandom();

    @Override
    public String randomString(int length) {
        return randomString(length, ALPHANUM);
    }

    @Override
    public String randomString(int length, String chars) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    @Override
    public String randomString(int length, CharacterSet... characterSets) {
        return randomString(length);
    }

    @Override
    public String randomString(int minLength, int maxLength, String chars) {
        int length = minLength + random.nextInt(maxLength - minLength + 1);
        return randomString(length, chars);
    }

    @Override
    public String randomString(int minLength, int maxLength, CharacterSet... characterSets) {
        int length = minLength + random.nextInt(maxLength - minLength + 1);
        return randomString(length);
    }
}
