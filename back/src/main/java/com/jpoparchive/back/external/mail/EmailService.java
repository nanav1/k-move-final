package com.jpoparchive.back.external.mail;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

// 이메일 발송
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    // 발신 이메일 주소
    @Value("${app.mail.from}")
    private String from;

    // HTML 이메일 발송
    public void send(String to, String subject, String content) {

        if (from == null || from.isBlank()) {
            throw new BusinessException(ErrorCode.EMAIL_SEND_FAILED);
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);

            long start = System.nanoTime();

            mailSender.send(message);

            log.info("SMTP 메일 발송 소요 시간: {}ms",
                    (System.nanoTime() - start) / 1_000_000);

        } catch (MessagingException | MailException e) {
            log.error("SMTP 메일 발송 실패", e);
            throw new BusinessException(ErrorCode.EMAIL_SEND_FAILED);
        }
    }
}