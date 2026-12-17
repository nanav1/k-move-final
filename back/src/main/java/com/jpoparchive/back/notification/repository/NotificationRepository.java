package com.jpoparchive.back.notification.repository;

import com.jpoparchive.back.notification.entity.Notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Integer> {

    // 본인의 알림 목록 조회
    Slice<Notification>
    findAllByMember_IdOrderByCreatedAtDescNotificationIdDesc(
            Long memberId,
            Pageable pageable
    );

    // 읽지 않은 알림 개수
    long countByMember_IdAndReadFlagFalse(
            Long memberId
    );

    // 특정 회원의 특정 알림 조회
    Optional<Notification>
    findByNotificationIdAndMember_Id(
            Integer notificationId,
            Long memberId
    );

    // 중복 알림 존재 여부
    boolean existsByMember_IdAndDedupeKey(
            Long memberId,
            String dedupeKey
    );

    // 모든 알림 읽음 처리
    @Modifying
    @Query("""
        UPDATE Notification n
        SET n.readFlag = true
        WHERE n.member.id = :memberId
          AND n.readFlag = false
        """)
    int markAllAsRead(
            @Param("memberId") Long memberId
    );
}