package Messaging;

import test.EmailRecipientData;
import test.DatabaseEmailRecipientService;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.*;

public class BulkEailService {
    private AmazonSESEmailSender sesEmailSender;
    private DatabaseEmailRecipientService dbService;
    private int threadPoolSize;
    private int batchSize;
    private int delayBetweenBatchesMs;

    public BulkEailService(AmazonSESEmailSender sesEmailSender,
                               DatabaseEmailRecipientService dbService,
                               int threadPoolSize,
                               int batchSize,
                               int delayBetweenBatchesMs) {
        this.sesEmailSender = sesEmailSender;
        this.dbService = dbService;
        this.threadPoolSize = threadPoolSize;
        this.batchSize = batchSize;
        this.delayBetweenBatchesMs = delayBetweenBatchesMs;
    }


    public BulkEmailResult sendBulkEmails(List<EmailRecipientData> recipients,
                                          String subject,
                                          EmailTemplate template) {
        BulkEmailResult result = new BulkEmailResult();
        ExecutorService executor = Executors.newFixedThreadPool(threadPoolSize);

        System.out.println("Starting bulk email send...");
        System.out.println("Recipients: " + recipients.size());
        System.out.println("Thread pool size: " + threadPoolSize);
        System.out.println("Batch size: " + batchSize);
        System.out.println();

        // Process in batches
        for (int i = 0; i < recipients.size(); i += batchSize) {
            int end = Math.min(i + batchSize, recipients.size());
            List<EmailRecipientData> batch = recipients.subList(i, end);

            System.out.println("Processing batch " + ((i / batchSize) + 1) + " (" + batch.size() + " emails)...");

            List<Future<EmailSendResult>> futures = new ArrayList<>();

            // Submit batch tasks
            for (EmailRecipientData recipient : batch) {
                Future<EmailSendResult> future = executor.submit(() -> {
                    String recipientEmail = recipient.getEmail();

                    try {
                        // Render template
                        String personalizedBody = template.render(recipient);

                        // Send email
                        sesEmailSender.sendEmail(recipientEmail, subject, personalizedBody);

                        // Log success
                        if (dbService != null) {
                            dbService.logEmailSent(recipientEmail, subject, "SUCCESS", null);
                        }

                        return new EmailSendResult(recipientEmail, true, null);

                    } catch (Exception e) {
                        String errorMessage = e.getMessage();

                        // Log failure
                        if (dbService != null) {
                            dbService.logEmailSent(recipientEmail, subject, "FAILED", errorMessage);
                        }

                        return new EmailSendResult(recipientEmail, false, errorMessage);
                    }
                });
                futures.add(future);
            }

            // Collect results
            for (Future<EmailSendResult> future : futures) {
                try {
                    EmailSendResult sendResult = future.get();
                    if (sendResult.isSuccess()) {
                        result.incrementSuccess();
                        System.out.print("✓");
                    } else {
                        result.incrementFailure();
                        result.addError(sendResult.getEmail(), sendResult.getError());
                        System.out.print("x");
                    }
                } catch (Exception e) {
                    result.incrementFailure();
                    System.out.print("x");
                }
            }
            System.out.println();

            // Delay between batches
            if (end < recipients.size()) {
                try {
                    Thread.sleep(delayBetweenBatchesMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        executor.shutdown();
        result.markComplete();
        return result;
    }


    // Inner class for tracking individual send results
    private static class EmailSendResult {
        private String email;
        private boolean success;
        private String error;

        public EmailSendResult(String email, boolean success, String error) {
            this.email = email;
            this.success = success;
            this.error = error;
        }

        public String getEmail() { return email; }
        public boolean isSuccess() { return success; }
        public String getError() { return error; }
    }




}
