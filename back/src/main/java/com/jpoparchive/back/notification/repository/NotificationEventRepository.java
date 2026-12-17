package com.jpoparchive.back.notification.repository;

import com.jpoparchive.back.notification.entity.PendingNotificationEvent;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationEventRepository
        extends JpaRepository<
        PendingNotificationEvent, String
        > {

    // 실행할 시간이 된 미처리 이벤트 조회
    @Query("""
        SELECT e.eventKey
        FROM PendingNotificationEvent e
        WHERE e.processed = false
          AND e.dueAt <= :now
        ORDER BY e.dueAt ASC
        """)
    List<String> findDueKeys(

            @Param("now") LocalDateTime now,

            Pageable pageable
    );

    // 동일 이벤트의 동시 처리 방지
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PendingNotificationEvent>
    findOneByEventKey(String eventKey);
}