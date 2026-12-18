package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.admin.service.AdminCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConcertCollectionScheduler {

    private final AdminCollectionService collectionService;

    @Scheduled(cron = "${crawler.collection.cron:-}", zone = "Asia/Seoul")
    public void collectConcerts() {
        collectionService.startAutomatic();
    }
}