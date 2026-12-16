package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.mapper.MelonConcertMapper;
import com.jpoparchive.back.external.melon.MelonTicketCrawler;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConcertCollectionService {

    private final MelonTicketCrawler melonCrawler;
    private final MelonConcertMapper melonMapper;
    private final ConcertSaveService saveService;

    public void collectMelon(int pageCount) {

        if (pageCount < 1) {
            throw new IllegalArgumentException(
                    "수집 페이지 수는 1 이상이어야 합니다."
            );
        }

        int successCount = 0;
        int failCount = 0;

        // 1. 공연 공지 목록 수집
        List<MelonNoticeDto> notices =
                melonCrawler.crawlNoticePages(pageCount);

        log.info("멜론 공지 수집: {}건", notices.size());

        // 2. 공연별 상세 정보 수집
        for (MelonNoticeDto notice : notices) {

            try {
                MelonNoticeDetailDto detail =
                        melonCrawler.crawlNoticeDetail(
                                notice.externalNoticeId()
                        );

                // 3. 공통 DTO 변환
                ConcertCollectionDto dto =
                        melonMapper.toCollectionDto(detail);

                // 4. DB 저장
                Integer concertId = saveService.save(dto);

                successCount++;

                log.info("공연 처리 성공: id={}, title={}",
                        concertId, dto.title());

            } catch (Exception e) {

                failCount++;

                log.error("공연 처리 실패: noticeId={}",
                        notice.externalNoticeId(), e);
            }
        }

        log.info(
                "멜론 수집 종료: 전체={}, 성공={}, 실패={}",
                notices.size(), successCount, failCount
        );
    }
}