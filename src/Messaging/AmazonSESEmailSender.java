package Messaging;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailServiceClientBuilder;
import com.amazonaws.services.simpleemail.model.*;

public class AmazonSESEmailSender {

    private AmazonSimpleEmailService sesClient;
    private String fromEmail;

    public AmazonSESEmailSender(String accessKey, String secretKey, String region, String fromEmail) {
        BasicAWSCredentials awsCredentials = new BasicAWSCredentials(accessKey, secretKey);

        this.sesClient = AmazonSimpleEmailServiceClientBuilder.standard()
                .withRegion(region)
                .withCredentials(new AWSStaticCredentialsProvider(awsCredentials))
                .build();

        this.fromEmail = fromEmail;
    }

    /**
     * Send email using Amazon SES
     */
    public void sendEmail(String to, String subject, String htmlBody) throws Exception {
        SendEmailRequest request = new SendEmailRequest()
                .withDestination(new Destination().withToAddresses(to))
                .withMessage(new Message()
                        .withBody(new Body()
                                .withHtml(new Content()
                                        .withCharset("UTF-8")
                                        .withData(htmlBody)))
                        .withSubject(new Content()
                                .withCharset("UTF-8")
                                .withData(subject)))
                .withSource(fromEmail);

        sesClient.sendEmail(request);
    }

    /**
     * Send email with text body
     */
    public void sendTextEmail(String to, String subject, String textBody) throws Exception {
        SendEmailRequest request = new SendEmailRequest()
                .withDestination(new Destination().withToAddresses(to))
                .withMessage(new Message()
                        .withBody(new Body()
                                .withText(new Content()
                                        .withCharset("UTF-8")
                                        .withData(textBody)))
                        .withSubject(new Content()
                                .withCharset("UTF-8")
                                .withData(subject)))
                .withSource(fromEmail);

        sesClient.sendEmail(request);
    }
}

