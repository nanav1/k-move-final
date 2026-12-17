package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.mapper.MelonConcertMapper;
import com.jpoparchive.back.external.melon.MelonTicketCrawler;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.nio.file.Path;

import com.jpoparchive.back.concert.client.SetlistClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles({"dev", "mysql", "auth-local"})
@EnabledIfEnvironmentVariable(
        named = "RUN_CRAWLER_TEST",
        matches = "true"
)
class ConcertSaveServiceTest {
    @MockitoBean
    private SetlistClient setlistClient;
    @Autowired
    private MelonTicketCrawler crawler;

    @Autowired
    private MelonConcertMapper mapper;

    @Autowired
    private ConcertSaveService saveService;

    @Autowired
    private ConcertCollectionService collectionService;

    @Test
    void saveMelonConcertTest() {

        // 1. 멜론 공연 상세 수집
        MelonNoticeDetailDto detail =
                crawler.crawlNoticeDetail("13492");

        // 2. 공통 DTO 변환
        ConcertCollectionDto dto =
                mapper.toCollectionDto(detail);

        // 3. MySQL 저장
        Integer concertId = saveService.save(dto);

        assertNotNull(concertId);

        System.out.println("공연 ID: " + concertId);
        System.out.println("공연명: " + dto.title());

        // 4. 동일 데이터 중복 저장 확인
        Integer duplicateId = saveService.save(dto);

        assertEquals(concertId, duplicateId);

        System.out.println("중복 저장 확인 완료");
    }

    @Test
    void collectMelonTest() {

        collectionService.collectMelon(1);
    }

    @Test
    void collectTicketlinkTest() {

        collectionService.collectTicketlink(1);
    }

    @Test
    void collectNolTest() throws Exception {

        String html = Files.readString(
                Path.of("nol-upcoming.html")
        );

        collectionService.collectNol(html);
    }
}