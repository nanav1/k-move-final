package com.jpoparchive.back.member.scheduler;

import com.jpoparchive.back.member.service.MemberCleanupService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 회원 및 이메일 인증 데이터 정리 스케줄러
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberCleanupScheduler {

    private final MemberCleanupService memberCleanupService;


    // 매일 오전 4시 회원 관련 데이터 정리
    //               초 분 시 일 월 요일
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void cleanup() {

        log.info("회원 관련 데이터 정리 시작");

        // 미인증 회원 정리
        memberCleanupService.cleanupUnverifiedMembers();

        // 오래된 이메일 인증 데이터 정리
        memberCleanupService.cleanupExpiredTokens();

        log.info("회원 관련 데이터 정리 종료");
    }
}