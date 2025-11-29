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

    public List<EmailRecipientData> getPendingEmailsFromLog(int limit) throws SQLException {
        List<EmailRecipientData> recipients = new ArrayList<>();

        String query = "SELECT id, recipient_email, subject, body, priority " +
                "FROM email_log " +
                "WHERE status = 'pending' " +
                "AND (scheduled_time IS NULL OR scheduled_time <= NOW()) " +
                "ORDER BY priority DESC, created_at ASC " +
                "LIMIT ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    EmailRecipientData recipient = new EmailRecipientData(
                            rs.getString("recipient_email"),
                            "", "", "" // firstName, lastName, phoneNumber not needed
                    );

                    // Use existing fields to store email_log data
                    recipient.setTransactionId(String.valueOf(rs.getInt("id")));
                    recipient.setStatus(rs.getString("subject"));
                    // Body is fetched separately when needed

                    recipients.add(recipient);
                }
            }
        }

        return recipients;
    }

    /**
     * Get email body from email_log
     */
    public String getEmailBody(int emailId) throws SQLException {
        String query = "SELECT body FROM email_log WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, emailId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getString("body");
            }
        }

        return null;
    }

    /**
     * Update email_log status after sending
     */
    public void updateEmailLogStatus(int emailId, String status, String errorMessage) {
        String query;

        if ("sent".equals(status)) {
            query = "UPDATE email_log SET status = 'sent', sent_at = NOW(), " +
                    "attempts = attempts + 1 WHERE id = ?";
        } else {
            query = "UPDATE email_log SET status = 'failed', error_message = ?, " +
                    "attempts = attempts + 1, last_attempt_at = NOW() WHERE id = ?";
        }

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            if ("sent".equals(status)) {
                pstmt.setInt(1, emailId);
            } else {
                pstmt.setString(1, errorMessage);
                pstmt.setInt(2, emailId);
            }
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating email_log: " + e.getMessage());
        }
    }

    /**
     * Get failed emails that haven't exceeded max retry attempts
     */
    public List<EmailRecipientData> getFailedEmailsForRetry(int maxAttempts) throws SQLException {
        List<EmailRecipientData> recipients = new ArrayList<>();

        String query = "SELECT id, recipient_email, subject, body, priority, attempts " +
                "FROM email_log " +
                "WHERE status = 'failed' " +
                "AND attempts < ? " +
                "ORDER BY priority DESC, last_attempt_at ASC";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, maxAttempts);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    EmailRecipientData recipient = new EmailRecipientData(
                            rs.getString("recipient_email"),
                            "", "", ""
                    );

                    recipient.setTransactionId(String.valueOf(rs.getInt("id")));
                    recipient.setStatus(rs.getString("subject"));
                    recipient.setAmount(rs.getInt("attempts")); // Store current attempts

                    recipients.add(recipient);
                }
            }
        }

        return recipients;
    }

    /**
     * Get count of permanently failed emails (exceeded max attempts)
     */
    public int getPermanentlyFailedCount(int maxAttempts) throws SQLException {
        String query = "SELECT COUNT(*) as count FROM email_log " +
                "WHERE status = 'failed' AND attempts >= ?";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, maxAttempts);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("count");
            }
        }

        return 0;
    }
}





