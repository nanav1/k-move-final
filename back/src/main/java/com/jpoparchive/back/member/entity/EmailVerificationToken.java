package com.jpoparchive.back.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 이메일 인증 정보
@Entity
@Table(name = "email_verification_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerificationToken {

    // 인증 토큰 식별자
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 인증 대상 회원
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    // 인증 토큰 해시
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    // 토큰 유효기간
    @Column(nullable = false)
    private LocalDateTime expiresAt;

    // 사용 여부
    @Column(nullable = false)
    private boolean used;

    // 무효화 여부
    @Column(nullable = false)
    private boolean invalidated;

    // 인증번호 입력 실패 처리
    public void increaseFailedAttempts() {
        this.failedAttempts++;
    }


    // 인증번호 입력 실패 제한 확인
    public boolean isAttemptsExceeded(int maxAttempts) {
        return this.failedAttempts >= maxAttempts;
    }

    // 인증번호 입력 실패 횟수
    @Column(nullable = false, columnDefinition = "int default 0")
    private int failedAttempts = 0;

    // 생성 일시
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 인증 토큰 생성
    public EmailVerificationToken(
            Member member,
            String tokenHash,
            LocalDateTime expiresAt
    ) {
        this.member = member;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.used = false;
        this.invalidated = false;
    }

    // 최초 저장 시 생성 일시 설정
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // 유효기간 만료 확인
    public boolean isExpired() {
        return !LocalDateTime.now().isBefore(expiresAt);
    }

    // 토큰 사용 완료
    public void markAsUsed() {
        this.used = true;
    }

    // 토큰 무효화
    public void invalidate() {
        this.invalidated = true;
    }
}