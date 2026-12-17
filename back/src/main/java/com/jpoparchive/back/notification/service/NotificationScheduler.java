package com.jpoparchive.back.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final NotificationService notificationService;


    // 1분마다 예약된 공연 알림 확인
    @Scheduled(
            initialDelay = 60000,
            fixedDelay = 60000
    )
    public void processConcertNotifications() {

        for (String eventKey :
                notificationService.getDueEventKeys()) {

            try {

                notificationService
                        .processConcertEvent(eventKey);

            } catch (RuntimeException e) {

                log.error(
                        "공연 알림 처리 실패: {}",
                        eventKey,
                        e
                );
            }
        }
    }


    // 1분마다 예정된 예매 일정 확인
    @Scheduled(
            initialDelay = 60000,
            fixedDelay = 60000
    )
    public void processTicketNotifications() {

        try {

            notificationService
                    .processTicketReminders();

        } catch (RuntimeException e) {

            log.error("예매 알림 처리 실패", e);
        }
    }
}