package Messaging;

import test.EmailRecipientData;

// Concrete template implementations
public class PaymentConfirmationTemplate implements EmailTemplate {
    @Override
    public String render(EmailRecipientData recipient) {
        return "<html><body>" +
                "<h2>Payment Confirmation</h2>" +
                "<p>Dear " + recipient.getFullName() + ",</p>" +
                "<p>Your payment has been processed successfully.</p>" +
                "<table border='1' cellpadding='10' style='border-collapse: collapse;'>" +
                "<tr><td><strong>Transaction ID:</strong></td><td>" + recipient.getTransactionId() + "</td></tr>" +
                "<tr><td><strong>Amount:</strong></td><td>$" + String.format("%.2f", recipient.getAmount()) + "</td></tr>" +
                "<tr><td><strong>Status:</strong></td><td>" + recipient.getStatus() + "</td></tr>" +
                "</table>" +
                "<p>Thank you for your business!</p>" +
                "<p>Best regards,<br>Payment Team</p>" +
                "</body></html>";
    }
}
