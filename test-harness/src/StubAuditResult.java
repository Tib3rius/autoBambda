import burp.api.montoya.scanner.AuditResult;
import burp.api.montoya.scanner.audit.issues.AuditIssue;

import java.util.Collections;
import java.util.List;

public class StubAuditResult implements AuditResult {
    private final List<AuditIssue> issues;

    public StubAuditResult(List<AuditIssue> issues) {
        this.issues = issues != null ? issues : Collections.emptyList();
    }

    @Override
    public List<AuditIssue> auditIssues() {
        return issues;
    }
}
