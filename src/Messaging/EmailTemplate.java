package Messaging;

import test.EmailRecipientData;

public interface EmailTemplate {
    String render(EmailRecipientData recipient);
}




