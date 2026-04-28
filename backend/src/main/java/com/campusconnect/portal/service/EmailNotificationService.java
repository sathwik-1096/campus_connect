package com.campusconnect.portal.service;

import com.campusconnect.portal.model.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void send(String subject, String body, Collection<AppUser> recipients) {
        Set<String> emails = new LinkedHashSet<>();
        for (AppUser recipient : recipients) {
            if (recipient != null && recipient.getEmail() != null && !recipient.getEmail().isBlank()) {
                emails.add(recipient.getEmail());
            }
        }

        for (String email : emails) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(email);
            message.setSubject(subject);
            message.setText(body);
            try {
                mailSender.send(message);
            } catch (Exception ignored) {
                // Mail failures should not break portal workflows during development.
            }
        }
    }
}
