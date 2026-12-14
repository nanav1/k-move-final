package com.jpoparchive.back.external.mail;

import com.jpoparchive.back.member.repository.EmailVerificationTokenRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncEmailService {

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final EmailVerificationTokenRepository tokenRepository;

    // 인증 이메일 비동기 발송
    @Async("mailExecutor")
    public void sendVerificationEmail(
            Long tokenId,
            String email,
            String code,
            int expirationMinutes
    ) {

        try {

            // 만료되거나 무효화된 인증번호는 발송하지 않음
            if (!tokenRepository
                    .existsByIdAndUsedFalseAndInvalidatedFalseAndExpiresAtAfter(
                            tokenId,
                            LocalDateTime.now()
                    )) {
                return;
            }

            String content =
                    emailTemplateService.createVerificationContent(
                            code,
                            expirationMinutes
                    );

            emailService.send(
                    email,
                    "J-POP ARCHIVE 이메일 인증",
                    content
            );

        } catch (RuntimeException e) {

            log.error("비동기 인증 메일 발송 실패", e);

            tokenRepository.invalidateFailedToken(tokenId);
        }
    }
}