package com.jpoparchive.back.member.repository;

import com.jpoparchive.back.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

// 회원 데이터 접근
public interface MemberRepository extends JpaRepository<Member, Long> {

    // 이메일로 회원 조회
    Optional<Member> findByEmail(String email);

    // 이메일 중복 확인
    boolean existsByEmail(String email);

    // 닉네임 중복 확인
    boolean existsByNickname(String nickname);

    // 동시 이메일 인증 요청 방지
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findOneById(Long id);

    // 인증 토큰 중복 발급 방지
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findOneByEmail(String email);

    // 가입 후 일정 시간이 경과한 미인증 회원 ID 조회
    @Query("""
        SELECT m.id
        FROM Member m
        WHERE m.emailVerified = false
        AND m.createdAt <= :cutoff
        """)
    List<Long> findExpiredUnverifiedMemberIds(
            @Param("cutoff") LocalDateTime cutoff
    );
    // 등록된 프로필 이미지인지 확인
    boolean existsByProfileImageUrl(String profileImageUrl);

    Page<Member> findByEmailContainingIgnoreCaseOrNicknameContainingIgnoreCase(
            String email, String nickname, Pageable pageable
    );

}