package com.hireflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Configurable email dispatch service that operates cleanly even when SMTP is disabled or unconfigured.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${hireflow.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${hireflow.mail.from:no-reply@hireflow.local}")
    private String fromAddress;

    public boolean sendNotificationEmail(String toEmail, String subject, String body) {
        if (!mailEnabled || toEmail == null || toEmail.isBlank()) {
            return false;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.debug("Email dispatch skipped: JavaMailSender bean is unavailable");
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            return true;
        } catch (Exception ex) {
            log.warn("Failed to send email notification for subject '{}': {}", subject, ex.getMessage());
            return false;
        }
    }
}
