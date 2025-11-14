package Messaging;

import test.*;
import java.sql.Connection;
import java.util.List;

public class ThreePhaseEmailService {
    private Connection connection;
    private AmazonSESEmailSender sesEmailSender;
    private DatabaseEmailRecipientService dbService;
    private int maxRetryAttempts = 3;

    public ThreePhaseEmailService(Connection connection, AmazonSESEmailSender sesEmailSender) {
        this.connection = connection;
        this.sesEmailSender = sesEmailSender;
        this.dbService = new DatabaseEmailRecipientService(connection);
    }

    /**
     * Execute complete 3-phase email process
     */
    public void executeThreePhases(List<EmailRecipientData> recipients,
                                   String subject,
                                   EmailTemplate template) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("STARTING 3-PHASE EMAIL SEND PROCESS");
        System.out.println("=".repeat(70));
        System.out.println("Subject: " + subject);
        System.out.println("Total recipients: " + recipients.size());
        System.out.println("Max retry attempts: " + maxRetryAttempts);
        System.out.println("=".repeat(70));

        // PHASE 1: Initial send
        phase1_InitialSend(recipients, subject, template);

        // PHASE 2: Retry loop
        phase2_RetryLoop(subject);

        // PHASE 3: Report permanent failures
        phase3_ReportPermanentFailures(subject);

        System.out.println("\n" + "=".repeat(70));
        System.out.println("3-PHASE PROCESS COMPLETED");
        System.out.println("=".repeat(70));
    }

    /**
     * PHASE 1: Load all active email recipients from the database and send
     */
    private void phase1_InitialSend(List<EmailRecipientData> recipients,
                                    String subject,
                                    EmailTemplate template) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("PHASE 1: INITIAL EMAIL SEND");
        System.out.println("=".repeat(70));
        System.out.println("Recipients to process: " + recipients.size());
        System.out.println();

        int successCount = 0;
        int failureCount = 0;

        for (int i = 0; i < recipients.size(); i++) {
            EmailRecipientData recipient = recipients.get(i);
            System.out.print("[" + (i + 1) + "/" + recipients.size() + "] " + recipient.getEmail() + " ... ");

            try {
                // Render email body
                String emailBody = template.render(recipient);

                // Try to send email
                sesEmailSender.sendEmail(recipient.getEmail(), subject, emailBody);

                // SUCCESS: Log as SUCCESS with retry_count = 0
                dbService.logEmailWithRetry(
                        recipient.getEmail(),
                        subject,
                        emailBody,
                        "SUCCESS",
                        null,
                        0  // retry_count = 0
                );

                successCount++;
                System.out.println("✓ SUCCESS");

            } catch (Exception e) {
                // FAILED: Log as FAILED with retry_count = 1
                String errorMsg = e.getMessage();
                String emailBody = template.render(recipient);

                dbService.logEmailWithRetry(
                        recipient.getEmail(),
                        subject,
                        emailBody,
                        "FAILED",
                        errorMsg,
                        1  // retry_count = 1 (first failure)
                );

                failureCount++;
                System.out.println("✗ FAILED: " + errorMsg);
            }
        }

        System.out.println("\n" + "-".repeat(70));
        System.out.println("PHASE 1 COMPLETE");
        System.out.println("-".repeat(70));
        System.out.println("✓ Successful: " + successCount);
        System.out.println("✗ Failed: " + failureCount);
        System.out.println("-".repeat(70));

        // Move to Phase 2 if there were failures
        if (failureCount > 0) {
            System.out.println("\nProceeding to Phase 2 (Retry Loop)...");
        }
    }

    /**
     * PHASE 2: RETRY LOOP (up to 3 attempts)
     */
    private void phase2_RetryLoop(String subject) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("PHASE 2: RETRY LOOP");
        System.out.println("=".repeat(70));

        // Retry up to 3 times
        for (int attempt = 1; attempt <= maxRetryAttempts; attempt++) {
            System.out.println("\n--- RETRY ATTEMPT #" + attempt + " ---");

            try {
                // Fetch all FAILED emails with retry_count < 3
                List<FailedEmailData> failedEmails = dbService.getFailedEmailsForRetry(subject, maxRetryAttempts);

                if (failedEmails.isEmpty()) {
                    System.out.println("✓ No emails to retry. All done!");
                    break;  // Stop condition: no more emails to retry
                }

                System.out.println("Found " + failedEmails.size() + " failed emails to retry");
                System.out.println();

                int recoveredCount = 0;
                int stillFailingCount = 0;

                // For each failed email
                for (int i = 0; i < failedEmails.size(); i++) {
                    FailedEmailData failedEmail = failedEmails.get(i);
                    System.out.print("[" + (i + 1) + "/" + failedEmails.size() + "] " +
                            failedEmail.getRecipientEmail() +
                            " (prev attempts: " + failedEmail.getRetryCount() + ") ... ");

                    try {
                        // Try sending the email again
                        sesEmailSender.sendEmail(
                                failedEmail.getRecipientEmail(),
                                failedEmail.getSubject(),
                                failedEmail.getEmailBody()
                        );

                        // SUCCESS: Update to SUCCESS with retry_count = 0
                        dbService.logEmailWithRetry(
                                failedEmail.getRecipientEmail(),
                                failedEmail.getSubject(),
                                failedEmail.getEmailBody(),
                                "SUCCESS",
                                null,
                                0  // Reset retry_count to 0
                        );

                        recoveredCount++;
                        System.out.println("✓ SUCCESS (recovered)");

                    } catch (Exception e) {
                        // FAILED AGAIN: Increment retry_count by 1
                        String errorMsg = e.getMessage();
                        int newRetryCount = failedEmail.getRetryCount() + 1;

                        dbService.logEmailWithRetry(
                                failedEmail.getRecipientEmail(),
                                failedEmail.getSubject(),
                                failedEmail.getEmailBody(),
                                "FAILED",
                                errorMsg,
                                newRetryCount  // Increment retry_count
                        );

                        stillFailingCount++;
                        System.out.println("✗ FAILED (retry_count now: " + newRetryCount + "): " + errorMsg);
                    }
                }

                System.out.println("\n--- Retry Attempt #" + attempt + " Summary ---");
                System.out.println("✓ Recovered: " + recoveredCount);
                System.out.println("✗ Still failing: " + stillFailingCount);

                // Check if we should continue
                if (stillFailingCount == 0) {
                    System.out.println("\n✓ All emails recovered! No need for more retries.");
                    break;
                }

            } catch (Exception e) {
                System.err.println("Error during retry attempt: " + e.getMessage());
                e.printStackTrace();
            }
        }

        System.out.println("\n" + "-".repeat(70));
        System.out.println("PHASE 2 COMPLETE - Retry loop finished");
        System.out.println("-".repeat(70));
    }

    /**
     * PHASE 3: STOP CONDITION - Report permanently failed emails
     */
    private void phase3_ReportPermanentFailures(String subject) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("PHASE 3: PERMANENT FAILURE REPORT");
        System.out.println("=".repeat(70));

        try {
            // Fetch all emails with status = FAILED and retry_count >= 3
            List<FailedEmailData> permanentFailures =
                    dbService.getPermanentlyFailedEmails(subject, maxRetryAttempts);

            if (permanentFailures.isEmpty()) {
                System.out.println("✓✓✓ ALL EMAILS SUCCESSFULLY SENT!");
                System.out.println("No permanently failed emails.");
            } else {
                System.out.println("⚠️  WARNING: Some emails still failed after " + maxRetryAttempts + " attempts.");
                System.out.println("⚠️  Stopping retry process.");
                System.out.println();
                System.out.println("Permanently failed emails (" + permanentFailures.size() + "):");
                System.out.println();

                for (int i = 0; i < permanentFailures.size(); i++) {
                    FailedEmailData failed = permanentFailures.get(i);
                    System.out.println("  [" + (i + 1) + "] " + failed.getRecipientEmail());
                    System.out.println("      Total attempts: " + failed.getRetryCount());
                    System.out.println("      Last error: " + failed.getErrorMessage());
                    System.out.println();
                }
            }

        } catch (Exception e) {
            System.err.println("Error fetching permanent failures: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("-".repeat(70));
        System.out.println("PHASE 3 COMPLETE");
        System.out.println("-".repeat(70));
    }

}
