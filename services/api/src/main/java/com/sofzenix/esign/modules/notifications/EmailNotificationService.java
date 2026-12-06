package com.sofzenix.esign.modules.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final String FROM_ADDRESS = "noreply@sofzenix.dev";

    private final JavaMailSender mailSender;

    // Optional — if no mail sender is configured the bean still loads but logs instead of sending
    public EmailNotificationService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Send a signing invitation email to a recipient.
     * Runs asynchronously so it never blocks the HTTP request thread.
     */
    @Async
    public void sendSigningInvite(String recipientName, String recipientEmail,
                                  String senderOrg, String signingLink) {
        String subject = "[" + senderOrg + "] Please review and sign a document";
        String body = "Hello " + recipientName + ",\n\n"
                + senderOrg + " has requested your signature on a document.\n\n"
                + "Click the link below to open the secure eSign portal:\n"
                + signingLink + "\n\n"
                + "This link is unique to you. Do not forward it.\n\n"
                + "— Sofzenix eSign Platform";
        send(recipientEmail, subject, body);
    }

    /**
     * Send a signing reminder for a pending signature request.
     */
    @Async
    public void sendSigningReminder(String recipientName, String recipientEmail,
                                    String senderOrg, String signingLink) {
        String subject = "[" + senderOrg + "] Reminder: your signature is required";
        String body = "Hello " + recipientName + ",\n\n"
                + "This is a reminder that " + senderOrg + " is waiting for your signature.\n\n"
                + "Use the link below to complete signing:\n"
                + signingLink + "\n\n"
                + "— Sofzenix eSign Platform";
        send(recipientEmail, subject, body);
    }

    /**
     * Notify the document owner that all signatures have been collected.
     */
    @Async
    public void sendCompletionNotice(String ownerName, String ownerEmail,
                                     String documentName, String senderOrg) {
        String subject = "[" + senderOrg + "] Document fully signed: " + documentName;
        String body = "Hello " + ownerName + ",\n\n"
                + "All recipients have signed \"" + documentName + "\".\n"
                + "Log in to your Sofzenix dashboard to download the completed document and audit trail.\n\n"
                + "— Sofzenix eSign Platform";
        send(ownerEmail, subject, body);
    }

    /**
     * Notify the document owner that a recipient rejected the request.
     */
    @Async
    public void sendRejectionNotice(String ownerName, String ownerEmail,
                                    String recipientName, String documentName,
                                    String comment, String senderOrg) {
        String subject = "[" + senderOrg + "] Signature rejected: " + documentName;
        String body = "Hello " + ownerName + ",\n\n"
                + recipientName + " has declined to sign \"" + documentName + "\".\n"
                + (comment != null && !comment.isBlank() ? "Reason: " + comment + "\n" : "")
                + "\nLog in to your Sofzenix dashboard to review the request.\n\n"
                + "— Sofzenix eSign Platform";
        send(ownerEmail, subject, body);
    }

    @Async
    public void sendEmail(String to, String subject, String text) {
        send(to, subject, text);
    }

    // ── Private helper ────────────────────────────────────────────────────────

    private void send(String to, String subject, String text) {
        if (mailSender == null) {
            log.info("[MAIL DISABLED] to={} subject={}", to, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(FROM_ADDRESS);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("Email sent to={} subject={}", to, subject);
        } catch (MailException ex) {
            log.warn("Failed to send email to={} subject={} error={}", to, subject, ex.getMessage());
        }
    }
}
