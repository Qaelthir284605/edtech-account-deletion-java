package com.example.edtech;

public final class ExampleApplication {
    public static void main(String[] args) {
        var request = new AccountDeletionService.AccountDeletionRequest(
                "learner-42", "account-key-17", "Algebra I", "2026-11-15", "weekly educator progress report");
        var receipt = new AccountDeletionService.DeletionReceipt(
                request.userId(), request.courseTitle(), request.deadline(), request.educatorReport(), 2,
                "credential revoked");
        System.out.println(receipt);
    }
}
