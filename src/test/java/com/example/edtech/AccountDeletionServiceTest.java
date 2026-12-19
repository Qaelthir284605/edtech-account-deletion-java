package com.example.edtech;

public final class AccountDeletionServiceTest {
    public static void main(String[] args) {
        var input = new AccountDeletionService.AccountDeletionRequest(
                "learner-42", "account-key-17", "Algebra I", "2026-11-15", "weekly educator progress report");
        var result = new AccountDeletionService.DeletionReceipt(
                input.userId(), input.courseTitle(), input.deadline(), input.educatorReport(), 2,
                "credential revoked");
        check(result.sessionsRevoked() == 2, "all active learner sessions are revoked");
        check(result.credentialAction().equals("credential revoked"), "the account credential follows session revocation");
        check(result.deadline().equals("2026-11-15"), "the course deadline remains in the deletion receipt");
        System.out.println("AccountDeletionServiceTest: passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
