package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.dto.EmailVerificationResponse;
import com.jpoparchive.back.member.dto.EmailVerificationStatusResponse;
import com.jpoparchive.back.member.entity.EmailVerificationToken;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.EmailVerificationTokenRepository;
import com.jpoparchive.back.member.repository.MemberRepository;

import com.jpoparchive.back.external.mail.AsyncEmailService;
import org.springframework.core.task.TaskRejectedException;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;

// 이메일 인증 처리
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final MemberRepository memberRepository;
    private final EmailVerificationTokenRepository tokenRepository;

    private final EmailVerificationTokenService tokenService;
    private final AsyncEmailService asyncEmailService;
    private final TransactionTemplate transactionTemplate;

    // 인증번호 유효기간
    @Value("${app.auth.verification.expiration-minutes}")
    private int expirationMinutes;

    // 재발송 최소 간격
    @Value("${app.auth.verification.resend-interval-seconds}")
    private int resendIntervalSeconds;

    // 시간당 최대 발급 횟수
    @Value("${app.auth.verification.max-requests-per-hour}")
    private int maxRequestsPerHour;

    // 최대 입력 실패 횟수
    @Value("${app.auth.verification.max-attempts}")
    private int maxAttempts;


    // 이메일 인증번호 발송 및 재발송
    @Transactional(propagation = Propagation.NEVER)
    public EmailVerificationResponse sendVerificationEmail(Long memberId) {

        // 인증번호 발급 및 DB 저장
        VerificationMail mail = transactionTemplate.execute(status -> {

            Member member = memberRepository
                    .findOneById(memberId)
                    .orElse(null);

            // 발송 대상 확인
            if (member == null
                    || member.isEmailVerified()
                    || member.getStatus() == MemberStatus.SUSPENDED) {

                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }

            LocalDateTime now = LocalDateTime.now();

            // 발급 횟수 검증
            validateRequestLimit(memberId, now);

            // 기존 미사용 인증번호 무효화
            invalidatePreviousTokens(memberId);

            // 인증번호 생성 및 해시 처리
            String code = tokenService.generateCode();

            String tokenHash = tokenService.hashCode(
                    memberId,
                    code
            );

            // 인증번호 만료 시각
            LocalDateTime expiresAt =
                    now.plusMinutes(expirationMinutes);

            // 인증 정보 저장
            EmailVerificationToken verificationToken =
                    new EmailVerificationToken(
                            member,
                            tokenHash,
                            expiresAt
                    );

            EmailVerificationToken savedToken =
                    tokenRepository.save(verificationToken);

            return new VerificationMail(
                    savedToken.getId(),
                    member.getEmail(),
                    code,
                    expiresAt
            );
        });

        // DB 저장 완료 후 인증 메일 발송
        // DB 저장 완료 후 비동기 이메일 발송 요청
        try {

            asyncEmailService.sendVerificationEmail(
                    mail.tokenId(),
                    mail.email(),
                    mail.code(),
                    expirationMinutes
            );

        } catch (TaskRejectedException e) {

            tokenRepository.invalidateFailedToken(mail.tokenId());

            throw new BusinessException(
                    ErrorCode.EMAIL_SEND_FAILED
            );
        }

        // 인증번호 만료 시각 반환
        return new EmailVerificationResponse(
                mail.expiresAt()
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
        );
    }


    // 인증번호 발급 횟수 검증
    private void validateRequestLimit(
            Long memberId,
            LocalDateTime now
    ) {

        // 재발송 최소 간격 검증
        long recentRequests =
                tokenRepository.countByMember_IdAndCreatedAtAfter(
                        memberId,
                        now.minusSeconds(resendIntervalSeconds)
                );

        if (recentRequests > 0) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }

        // 시간당 발급 횟수 검증
        long hourlyRequests =
                tokenRepository.countByMember_IdAndCreatedAtAfter(
                        memberId,
                        now.minusHours(1)
                );

        if (hourlyRequests >= maxRequestsPerHour) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }
    }

    // 기존 이메일 인증 상태 조회
    @Transactional(readOnly = true)
    public EmailVerificationStatusResponse getVerificationStatus(
            Long memberId
    ) {

        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED)
                );

        // 인증 대상 확인
        if (member.isEmailVerified()
                || member.getStatus() == MemberStatus.SUSPENDED) {

            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 최신 미사용 인증번호 조회
        EmailVerificationToken token = tokenRepository
                .findFirstByMember_IdAndUsedFalseAndInvalidatedFalseOrderByIdDesc(
                        memberId
                )
                .orElse(null);

        // 발급된 인증번호가 없는 경우
        if (token == null) {

            return new EmailVerificationStatusResponse(
                    member.getEmail(),
                    null,
                    true
            );
        }

        // 기존 인증 상태 반환
        return new EmailVerificationStatusResponse(
                member.getEmail(),
                token.getExpiresAt()
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli(),
                token.isAttemptsExceeded(maxAttempts)
        );
    }

    // 기존 인증번호 무효화
    private void invalidatePreviousTokens(Long memberId) {

        var tokens = tokenRepository
                .findAllByMember_IdAndUsedFalseAndInvalidatedFalse(
                        memberId
                );

        tokens.forEach(EmailVerificationToken::invalidate);
    }

    // 이메일 인증
    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            noRollbackFor = BusinessException.class
    )
    public void verifyEmail(Long memberId, String code) {

        // 회원 조회 및 잠금
        Member member = memberRepository
                .findOneById(memberId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_VERIFICATION_TOKEN
                ));

        // 이용 정지 회원 차단
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        // 최신 미사용 인증번호 조회
        EmailVerificationToken verificationToken =
                tokenRepository
                        .findFirstByMember_IdAndUsedFalseAndInvalidatedFalseOrderByIdDesc(
                                memberId
                        )
                        .orElseThrow(() -> new BusinessException(
                                ErrorCode.INVALID_VERIFICATION_TOKEN
                        ));

        // 유효기간 만료 확인
        if (verificationToken.isExpired()) {
            throw new BusinessException(
                    ErrorCode.VERIFICATION_TOKEN_EXPIRED
            );
        }

        // 입력 실패 횟수 제한
        if (verificationToken.isAttemptsExceeded(maxAttempts)) {
            throw new BusinessException(
                    ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED
            );
        }

        // 인증번호 일치 여부 확인
        if (!tokenService.matches(
                memberId,
                code,
                verificationToken.getTokenHash()
        )) {

            verificationToken.increaseFailedAttempts();

            if (verificationToken.isAttemptsExceeded(maxAttempts)) {
                throw new BusinessException(
                        ErrorCode.VERIFICATION_ATTEMPTS_EXCEEDED
                );
            }

            throw new BusinessException(
                    ErrorCode.INVALID_VERIFICATION_TOKEN
            );
        }

        // 이메일 인증 완료
        member.verifyEmail();

        // 인증번호 사용 처리
        verificationToken.markAsUsed();
    }


    // 이메일 발송용 내부 데이터
    private record VerificationMail(
            Long tokenId,
            String email,
            String code,
            LocalDateTime expiresAt
    ) {}
}