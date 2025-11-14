package test;

public class FailedEmailData {
    private String recipientEmail;
    private String subject;
    private String emailBody;
    private String errorMessage;
    private int retryCount;

    public FailedEmailData(String recipientEmail, String subject, String emailBody,
                           String errorMessage, int retryCount) {
        this.recipientEmail = recipientEmail;
        this.subject = subject;
        this.emailBody = emailBody;
        this.errorMessage = errorMessage;
        this.retryCount = retryCount;
    }

    // Getters
    public String getRecipientEmail() { return recipientEmail; }
    public String getSubject() { return subject; }
    public String getEmailBody() { return emailBody; }
    public String getErrorMessage() { return errorMessage; }
    public int getRetryCount() { return retryCount; }
}
