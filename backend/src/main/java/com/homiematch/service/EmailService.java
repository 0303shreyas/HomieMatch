package com.homiematch.service;

import com.homiematch.entity.EmailLog;
import com.homiematch.enums.EmailStatus;
import com.homiematch.repository.EmailLogRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends transactional emails for key platform events (module 8). Failures are
 * caught and logged rather than propagated - email is a best-effort side
 * channel and must never break the request that triggered it (module 12).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;
    private final ActivityLogService activityLogService;

    @Value("${app.mail.from}")
    private String fromAddress;

    @Value("${app.mail.enabled}")
    private boolean mailEnabled;

    @Async("taskExecutor")
    public void send(String toEmail, String subject, String body) {
        if (!mailEnabled) {
            log.info("Mail disabled - skipping email to {} ({})", toEmail, subject);
            recordLog(toEmail, subject, EmailStatus.SENT, "Mail sending disabled - logged only");
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(body, true);
            mailSender.send(message);
            recordLog(toEmail, subject, EmailStatus.SENT, null);
            activityLogService.logSystem("EMAIL_SENT", "Email sent to " + toEmail + ": " + subject);
        } catch (Exception ex) {
            log.error("Failed to send email to {}: {}", toEmail, ex.getMessage());
            recordLog(toEmail, subject, EmailStatus.FAILED, ex.getMessage());
            activityLogService.logSystem("EMAIL_FAILED", "Email to " + toEmail + " failed: " + ex.getMessage());
        }
    }

    private void recordLog(String toEmail, String subject, EmailStatus status, String error) {
        EmailLog logEntry = EmailLog.builder()
                .recipientEmail(toEmail)
                .subject(subject)
                .status(status)
                .errorMessage(error)
                .build();
        emailLogRepository.save(logEntry);
    }
}
