package com.jpoparchive.back.member.repository;

import com.jpoparchive.back.member.entity.EmailVerificationToken;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


// 이메일 인증 정보 조회
public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, Long> {

    // 회원별 최신 미사용 인증번호 조회
    Optional<EmailVerificationToken>
    findFirstByMember_IdAndUsedFalseAndInvalidatedFalseOrderByIdDesc(
            Long memberId
    );


    // 회원별 미사용 인증번호 목록 조회
    List<EmailVerificationToken>
    findAllByMember_IdAndUsedFalseAndInvalidatedFalse(
            Long memberId
    );


    // 지정된 시간 이후 인증번호 발급 횟수 조회
    long countByMember_IdAndCreatedAtAfter(
            Long memberId,
            LocalDateTime createdAt
    );

    // 특정 회원의 이메일 인증 데이터 전체 삭제
    @Modifying
    @Query("""
        DELETE FROM EmailVerificationToken t
        WHERE t.member.id = :memberId
        """)
    int deleteAllByMemberId(
            @Param("memberId") Long memberId
    );


    // 만료 후 보존 기간이 경과한 인증 데이터 삭제
    @Modifying
    @Query("""
        DELETE FROM EmailVerificationToken t
        WHERE t.expiresAt <= :cutoff
        """)
    int deleteExpiredTokens(
            @Param("cutoff") LocalDateTime cutoff
    );
}