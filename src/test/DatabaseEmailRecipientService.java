package test;

/*
- Connects to  database
- runs SQL queries
- Gets recipient information
- Logs email sending status

- getAllActiveRecipients() -> Get all active users
- getRecipientsByBatchId(batchId) -> Get users for specific batch
- logEmailSent(email, status) -> Save email log to database

 */

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseEmailRecipientService {

    private Connection connection;

    public DatabaseEmailRecipientService(Connection connection) {
        this.connection = connection;
    }

    public List<EmailRecipientData> getAllActiveRecipients() throws SQLException {
        List<EmailRecipientData> recipients = new ArrayList<>();

        String query = "SELECT email, first_name, last_name, phone_number " +
                "FROM recipients WHERE is_active = 1 OR is_active = true";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                EmailRecipientData recipient = new EmailRecipientData(
                        rs.getString("email"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("phone_number")
                );
                recipients.add(recipient);
            }
        }

        return recipients;
    }

    public List<EmailRecipientData> getRecipientsByBatchId(String batchId) throws SQLException {
        List<EmailRecipientData> recipients = new ArrayList<>();

        String query = "SELECT r.email, r.first_name, r.last_name, r.phone_number, " +
                "t.transaction_id, t.amount, t.status " +
                "FROM recipients r " +
                "JOIN transactions t ON r.id = t.recipient_id " +
                "WHERE t.batch_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, batchId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    EmailRecipientData recipient = new EmailRecipientData(
                            rs.getString("email"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getString("phone_number")
                    );
                    recipient.setTransactionId(rs.getString("transaction_id"));
                    recipient.setAmount(rs.getDouble("amount"));
                    recipient.setStatus(rs.getString("status"));

                    recipients.add(recipient);
                }
            }
        }

        return recipients;
    }

    /**
     * Log email with retry_count and email_body
     */
    public void logEmailWithRetry(String recipientEmail, String subject, String emailBody,
                                  String status, String errorMessage, int retryCount) {
        String query = "INSERT INTO email_logs (recipient_email, subject, email_body, status, error_message, retry_count, sent_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, NOW()) " +
                "ON DUPLICATE KEY UPDATE " +
                "email_body = VALUES(email_body), " +
                "status = VALUES(status), " +
                "error_message = VALUES(error_message), " +
                "retry_count = VALUES(retry_count), " +
                "sent_at = NOW()";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, recipientEmail);
            pstmt.setString(2, subject);
            pstmt.setString(3, emailBody);
            pstmt.setString(4, status);
            pstmt.setString(5, errorMessage);
            pstmt.setInt(6, retryCount);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error logging email: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Get failed emails with retry_count < maxRetries
     */
    public List<FailedEmailData> getFailedEmailsForRetry(String subject, int maxRetries) throws SQLException {
        List<FailedEmailData> failedEmails = new ArrayList<>();

        // Get distinct failed emails with their latest retry_count
        String query = "SELECT recipient_email, subject, email_body, error_message, " +
                "MAX(retry_count) as max_retry_count " +
                "FROM email_logs " +
                "WHERE subject = ? " +
                "AND status = 'FAILED' " +
                "GROUP BY recipient_email, subject, email_body, error_message " +
                "HAVING MAX(retry_count) < ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, subject);
            pstmt.setInt(2, maxRetries);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    FailedEmailData failedEmail = new FailedEmailData(
                            rs.getString("recipient_email"),
                            rs.getString("subject"),
                            rs.getString("email_body"),
                            rs.getString("error_message"),
                            rs.getInt("max_retry_count")
                    );
                    failedEmails.add(failedEmail);
                }
            }
        }

        return failedEmails;
    }

    /**
     * Get permanently failed emails (retry_count >= maxRetries)
     */
    public List<FailedEmailData> getPermanentlyFailedEmails(String subject, int maxRetries) throws SQLException {
        List<FailedEmailData> permanentFailures = new ArrayList<>();

        String query = "SELECT recipient_email, subject, email_body, error_message, " +
                "MAX(retry_count) as max_retry_count " +
                "FROM email_logs " +
                "WHERE subject = ? " +
                "AND status = 'FAILED' " +
                "GROUP BY recipient_email, subject, email_body, error_message " +
                "HAVING MAX(retry_count) >= ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, subject);
            pstmt.setInt(2, maxRetries);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    FailedEmailData failedEmail = new FailedEmailData(
                            rs.getString("recipient_email"),
                            rs.getString("subject"),
                            rs.getString("email_body"),
                            rs.getString("error_message"),
                            rs.getInt("max_retry_count")
                    );
                    permanentFailures.add(failedEmail);
                }
            }
        }

        return permanentFailures;
    }
    public void logEmailSent(String recipientEmail, String subject, String status, String errorMessage) {
        logEmailWithRetry(recipientEmail, subject, null, status, errorMessage, 0);
    }
}





