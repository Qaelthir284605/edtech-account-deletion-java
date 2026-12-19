package com.example.edtech;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AccountDeletionService {
    private static final Pattern SESSION = Pattern.compile("\\\"session_id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final InfraiClient infrai;

    public AccountDeletionService(InfraiClient infrai) { this.infrai = infrai; }

    public DeletionReceipt deleteAccount(AccountDeletionRequest request) throws IOException, InterruptedException {
        String sessions = infrai.listSessions(request.userId());
        Matcher matcher = SESSION.matcher(sessions);
        int revoked = 0;
        while (matcher.find()) { infrai.revokeSession(matcher.group(1)); revoked++; }
        infrai.revokeAccountKey(request.accountKeyId());
        return new DeletionReceipt(request.userId(), request.courseTitle(), request.deadline(),
                request.educatorReport(), revoked, "credential revoked");
    }

    public record AccountDeletionRequest(String userId, String accountKeyId, String courseTitle,
                                         String deadline, String educatorReport) {}
    public record DeletionReceipt(String userId, String courseTitle, String deadline,
                                  String educatorReport, int sessionsRevoked, String credentialAction) {}
}
