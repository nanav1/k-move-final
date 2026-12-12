package com.jpoparchive.back.member.service;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.repository.EmailVerificationTokenRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// 회원 및 이메일 인증 데이터 정리
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberCleanupService {

    private final MemberRepository memberRepository;
    private final EmailVerificationTokenRepository tokenRepository;


    // 미인증 회원 정리
    @Transactional
    public int cleanupUnverifiedMembers() {

        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);

        List<Long> memberIds =
                memberRepository.findExpiredUnverifiedMemberIds(cutoff);

        int deletedCount = 0;

        for (Long memberId : memberIds) {

            // 회원 잠금 및 인증 상태 재확인
            Member member = memberRepository
                    .findOneById(memberId)
                    .orElse(null);

            if (member == null || member.isEmailVerified()) {
                continue;
            }

            // 관련 이메일 인증 데이터 먼저 삭제
            tokenRepository.deleteAllByMemberId(memberId);

            // 미인증 회원 삭제
            memberRepository.delete(member);

            deletedCount++;
        }

        log.info("미인증 회원 정리 완료: {}건", deletedCount);

        return deletedCount;
    }


    // 오래된 이메일 인증 데이터 정리
    @Transactional
    public int cleanupExpiredTokens() {

        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);

        int deletedCount =
                tokenRepository.deleteExpiredTokens(cutoff);

        log.info("이메일 인증 데이터 정리 완료: {}건", deletedCount);

        return deletedCount;
    }
}