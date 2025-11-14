package Messaging;

import test.EmailRecipientData;

public class PaymentReminderTemplate implements EmailTemplate {
    @Override
    public String render(EmailRecipientData recipient) {
        return "<html><body>" +
                "<h2>Payment Reminder</h2>" +
                "<p>Dear " + recipient.getFullName() + ",</p>" +
                "<p>This is a reminder that you have a pending payment.</p>" +
                "<p><strong>Amount Due:</strong> $" + String.format("%.2f", recipient.getAmount()) + "</p>" +
                "<p><strong>Transaction ID:</strong> " + recipient.getTransactionId() + "</p>" +
                "<p>Please complete your payment at your earliest convenience.</p>" +
                "<p>Best regards,<br>P4Paybatch Team</p>" +
                "</body></html>";
    }

}
