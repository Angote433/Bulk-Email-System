package service;
import Messaging.*;
import test.ConfigLoader;
import test.DatabaseConfig;
import test.DatabaseEmailRecipientService;
import test.EmailRecipientData;

import java.sql.Connection;
import java.util.List;


public class EmailSevice {
    private final String configPath;

    public EmailSevice(String filePath) {
        this.configPath = filePath;
    }




    public void executeThreePhase() throws Exception {
        System.out.println("========================================");
        System.out.println("Email initialised");
        System.out.println("========================================\n");

        Connection connection = null;
        ConfigLoader st = new ConfigLoader("config.properties");

        try {
            // Connect to database
            System.out.println("Connecting to database...");
            DatabaseConfig dbConfig = new DatabaseConfig(
                    st.getDbUrl(),
                    st.getDbUsername(),
                    st.getDbPassword()
            );
            connection = dbConfig.getConnection();
            System.out.println("Database connected\n");

            // Get pending emails from email_log table
            DatabaseEmailRecipientService dbService = new DatabaseEmailRecipientService(connection);
            System.out.println("Fetching pending emails from email_log...");
            List<EmailRecipientData> recipients = dbService.getPendingEmailsFromLog(100);
            System.out.println("Found " + recipients.size() + " pending emails\n");

            if (recipients.isEmpty()) {
                System.out.println("No pending emails found in email_log table.");

                // Check if there are failed emails to retry
                List<EmailRecipientData> failedEmails = dbService.getFailedEmailsForRetry(3);
                if (!failedEmails.isEmpty()) {
                    System.out.println("\nFound " + failedEmails.size() + " failed emails to retry.");
                    System.out.println("Run retryFailedEmails() to retry them.");
                }
                return;
            }

            // Initialize AWS SES
            System.out.println("Initializing AWS SES...");
            AmazonSESEmailSender sesEmailSender = new AmazonSESEmailSender(
                    st.getAwsAccessKey(),
                    st.getAwsSecretKey(),
                    st.getAwsRegion(),
                    st.getAwsSesFromEmail()
            );
            System.out.println("✓ AWS SES initialized\n");

            // Confirm before sending
            System.out.println("========================================");
            System.out.println("READY TO SEND EMAILS FROM email_log");
            System.out.println("========================================");
            System.out.println("Pending emails: " + recipients.size());
            System.out.println("\nPress Enter to start, or Ctrl+C to cancel...");
            System.in.read();

            // Send emails
            int successCount = 0;
            int failureCount = 0;

            for (int i = 0; i < recipients.size(); i++) {
                EmailRecipientData recipient = recipients.get(i);
                int emailId = Integer.parseInt(recipient.getTransactionId());
                String subject = recipient.getStatus();

                System.out.println("[" + (i + 1) + "/" + recipients.size() + "] Sending to: " +
                        recipient.getEmail());
                System.out.println("  Subject: " + subject);

                try {
                    // Get email body from database
                    String emailBody = dbService.getEmailBody(emailId);

                    if (emailBody == null) {
                        throw new Exception("Email body not found in database");
                    }

                    // Send using AWS SES
                    sesEmailSender.sendEmail(recipient.getEmail(), subject, emailBody);

                    // Update status to 'sent'
                    dbService.updateEmailLogStatus(emailId, "sent", null);
                    successCount++;
                    System.out.println("  ✓ Sent successfully\n");

                } catch (Exception e) {
                    // Update status to 'failed'
                    dbService.updateEmailLogStatus(emailId, "failed", e.getMessage());
                    failureCount++;
                    System.out.println("  ✗ Failed: " + e.getMessage() + "\n");
                }

                // Delay between emails to avoid rate limits
                Thread.sleep(500);
            }

            // Summary
            System.out.println("\n========================================");
            System.out.println("SENDING COMPLETE");
            System.out.println("========================================");
            System.out.println("Total processed: " + recipients.size());
            System.out.println("Successfully sent: " + successCount);
            System.out.println("Failed: " + failureCount);
            System.out.println("========================================");

            // Ask about retrying failed emails
            if (failureCount > 0) {
                System.out.println( failureCount + " emails failed.");
                System.out.println("Would you like to retry them now? (Press Enter to retry, Ctrl+C to skip)");
            }

            System.out.println("\nTo view results, run:");
            System.out.println("SELECT recipient_email, status, attempts, sent_at, error_message");
            System.out.println("FROM email_log ORDER BY created_at DESC;");

        } catch (Exception e) {
            System.err.println("\nError: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                    System.out.println("\nDatabase connection closed");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
