import burp.api.montoya.utilities.shell.ShellUtils;
import burp.api.montoya.utilities.shell.ExecuteOptions;

public class StubShellUtils implements ShellUtils {
    private static final String ERR = "shellUtils() not implemented in test harness — security risk";
    @Override public String dangerouslyExecute(String command) { throw new UnsupportedOperationException(ERR); }
    @Override public String dangerouslyExecute(ExecuteOptions options, String command) { throw new UnsupportedOperationException(ERR); }
    @Override public String execute(String... command) { throw new UnsupportedOperationException(ERR); }
    @Override public String execute(ExecuteOptions options, String... command) { throw new UnsupportedOperationException(ERR); }
}
