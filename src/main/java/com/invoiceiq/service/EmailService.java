package com.invoiceiq.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    /** Sends a password reset link to the given email address. */
    public void sendResetEmail(String to, String resetLink) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(to);
        msg.setSubject("InvoiceIQ – Password Reset");
        msg.setText("Click the link below to reset your password:\n\n" + resetLink +
                    "\n\nThis link expires in 24 hours.");
        mailSender.send(msg);
    }
}
