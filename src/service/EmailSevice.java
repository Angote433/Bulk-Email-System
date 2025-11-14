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

    public EmailSevice(String filePath){
        this.configPath = filePath;
    }

    public void execute()throws Exception{
        System.out.println("Step 1: Loading configuration...");
        ConfigLoader config = new ConfigLoader("config.properties");
        System.out.println("Configuraton loaded");
        System.out.println("  AWS Region: " + config.getAwsRegion());
        System.out.println("  From Email: " + config.getAwsSesFromEmail());
        System.out.println("  Thread Pool: " + config.getThreadPoolSize());
        System.out.println("  Batch Size: " + config.getBatchSize());
        System.out.println();

        //db connection
        System.out.println("Step 2: Connecting to database...");
        DatabaseConfig dbConfig = new DatabaseConfig(config.getDbUrl(),config.getDbUsername(),config.getDbPassword());
        Connection connection = dbConfig.getConnection();
        System.out.println("Database connected");
        System.out.println();

        //Get recipients from the database
        System.out.println("Fetching recipients from the database");
        DatabaseEmailRecipientService dbService = new DatabaseEmailRecipientService(connection);
        List<EmailRecipientData> recipients = dbService.getAllActiveRecipients();

        System.out.println(" Found " + recipients.size() + " recipients:");
        for (EmailRecipientData r : recipients) {
            System.out.println("  - " + r.getFullName() + " <" + r.getEmail() + ">");
        }
        System.out.println();

        if (recipients.isEmpty()) {
            System.out.println("No recipients found. Exiting.");
            return;
        }

        //  Initialize AWS SES
        System.out.println("Step 4: Initializing AWS SES...");
        AmazonSESEmailSender sesEmailSender = new AmazonSESEmailSender(
                config.getAwsAccessKey(),
                config.getAwsSecretKey(),
                config.getAwsRegion(),
                config.getAwsSesFromEmail()
        );
        System.out.println(" AWS SES initialized");
        System.out.println();

        // STEP 5: Initialize bulk email service
        System.out.println("Step 5: Initializing bulk email service...");
        BulkEailService bulkService = new BulkEailService(
                sesEmailSender,
                dbService,
                config.getThreadPoolSize(),
                config.getBatchSize(),
                config.getDelayBetweenBatchesMs()
        );
        System.out.println(" Bulk email service ready");
        System.out.println();

        // STEP 6: Confirm before sending
        System.out.println("========================================");
        System.out.println("READY TO SEND EMAILS");
        System.out.println("========================================");
        System.out.println("Recipients: " + recipients.size());
        System.out.println("Subject: Test Email from Bulk Email System");
        System.out.println("\nPress Enter to send emails, or Ctrl+C to cancel...");
        System.in.read();
        System.out.println();

        // STEP 7: Send emails
        System.out.println("Step 6: Sending bulk emails...\n");

        String subject = "Test Email from Bulk Email System";
        EmailTemplate template = new PaymentConfirmationTemplate();

        BulkEmailResult result = bulkService.sendBulkEmails(
                recipients,
                subject,
                template
        );

        // STEP 8: Show results
        System.out.println(result.getDetailedReport());

        System.out.println("\nTest completed successfully!");
        System.out.println("All emails logged to database");
        System.out.println("\nCheck email_logs table for details:");
        System.out.println("  SELECT * FROM email_logs ORDER BY sent_at DESC;");

    }
    public  void executeThreePhase() {
        System.out.println("========================================");
        System.out.println("3-PHASE BULK EMAIL SYSTEM TEST");
        System.out.println("========================================\n");

        Connection connection = null;

        try {
            // Load configuration
            System.out.println("Loading configuration...");
            ConfigLoader config = new ConfigLoader("config.properties");
            System.out.println("✓ Configuration loaded\n");

            // Connect to database
            System.out.println("Connecting to database...");
            DatabaseConfig dbConfig = new DatabaseConfig(
                    config.getDbUrl(),
                    config.getDbUsername(),
                    config.getDbPassword()
            );
            connection = dbConfig.getConnection();
            System.out.println("✓ Database connected\n");

            // Get recipients
            System.out.println("Fetching recipients from database...");
            DatabaseEmailRecipientService dbService = new DatabaseEmailRecipientService(connection);
            List<EmailRecipientData> recipients = dbService.getAllActiveRecipients();
            System.out.println("✓ Found " + recipients.size() + " recipients\n");

            if (recipients.isEmpty()) {
                System.out.println("⚠ No recipients found. Exiting.");
                return;
            }

            // Initialize AWS SES
            System.out.println("Initializing AWS SES...");
            AmazonSESEmailSender sesEmailSender = new AmazonSESEmailSender(
                    config.getAwsAccessKey(),
                    config.getAwsSecretKey(),
                    config.getAwsRegion(),
                    config.getAwsSesFromEmail()
            );
            System.out.println("✓ AWS SES initialized\n");

            // Initialize 3-phase email service
            ThreePhaseEmailService threePhaseService = new ThreePhaseEmailService(
                    connection,
                    sesEmailSender
            );

            // Confirm before sending
            System.out.println("========================================");
            System.out.println("READY TO START 3-PHASE EMAIL PROCESS");
            System.out.println("========================================");
            System.out.println("Recipients: " + recipients.size());
            System.out.println("Subject: Test Email - 3 Phase System");
            System.out.println("\nPress Enter to start, or Ctrl+C to cancel...");
            System.in.read();

            // Execute all 3 phases
            String subject = "Test Email - 3 Phase System";
            EmailTemplate template = new PaymentConfirmationTemplate()
                    ;

            threePhaseService.executeThreePhases(recipients, subject, template);

            System.out.println("\n✓ All phases completed!");
            System.out.println("\nCheck email_logs table:");
            System.out.println("  SELECT recipient_email, status, retry_count, sent_at");
            System.out.println("  FROM email_logs");
            System.out.println("  WHERE subject = '" + subject + "'");
            System.out.println("  ORDER BY recipient_email, sent_at;");

        } catch (Exception e) {
            System.err.println("\n✗ Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                    System.out.println("\n✓ Database connection closed");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

}
