package com.jpoparchive.back.concert.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConcertCollectionScheduler {

    private final ConcertCollectionService collectionService;

    @Value("${crawler.collection.pages:1}")
    private int pageCount;

    @Value("${crawler.nol.enabled:false}")
    private boolean nolEnabled;

    // 공연 및 예매 정보 자동 수집
    @Async("concertCollectionExecutor")
//    @EventListener(ApplicationReadyEvent.class) 서버 실행시 크롤링 시작
    @Scheduled(
            cron = "${crawler.collection.cron:-}",
            zone = "Asia/Seoul"
    )
    public void collectConcerts() {

        log.info("공연 자동 수집 시작");

        collect(
                "MELON",
                () -> collectionService.collectMelon(pageCount)
        );

        collect(
                "TICKETLINK",
                () -> collectionService.collectTicketlink(pageCount)
        );

        if (nolEnabled) {
            collect(
                    "NOL",
                    collectionService::collectNol
            );
        }

        log.info("공연 자동 수집 종료");
    }

    // 예매처별 독립적인 실패 처리
    private void collect(
            String source,
            Runnable task
    ) {
        try {

            log.info("{} 수집 시작", source);

            task.run();

            log.info("{} 수집 종료", source);

        } catch (RuntimeException e) {

            log.error("{} 수집 실패", source, e);
        }
    }
}