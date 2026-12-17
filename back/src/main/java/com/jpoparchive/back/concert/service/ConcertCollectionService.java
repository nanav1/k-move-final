package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.mapper.MelonConcertMapper;
import com.jpoparchive.back.external.melon.MelonTicketCrawler;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.jpoparchive.back.concert.mapper.TicketlinkConcertMapper;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketParser;
import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDto;
import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDetailDto;

import com.jpoparchive.back.external.nol.NolRscParser;
import com.jpoparchive.back.external.nol.NolConcertMapper;
import com.jpoparchive.back.external.nol.dto.NolNoticeDto;
import com.jpoparchive.back.external.nol.NolTicketCrawler;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConcertCollectionService {

    private final MelonTicketCrawler melonCrawler;
    private final MelonConcertMapper melonMapper;
    private final ConcertSaveService saveService;

    private final TicketlinkTicketCrawler ticketlinkCrawler;
    private final TicketlinkTicketParser ticketlinkParser;
    private final TicketlinkConcertMapper ticketlinkMapper;

    private final NolTicketCrawler nolCrawler;
    private final NolRscParser nolParser;
    private final NolConcertMapper nolMapper;

    private final ConcertArtistLinkService artistLinkService;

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

                // 미연결 공연 아티스트 MBID 매칭
                artistLinkService.linkUnmatchedArtists(concertId);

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

    public void collectTicketlink(int pageCount) {

        if (pageCount < 1) {
            throw new IllegalArgumentException(
                    "수집 페이지 수는 1 이상이어야 합니다."
            );
        }

        int successCount = 0;
        int failCount = 0;

        // 1. 공연 공지 목록 수집
        List<TicketlinkNoticeDto> notices =
                ticketlinkCrawler.crawlNoticePages(pageCount);

        log.info("티켓링크 공지 수집: {}건", notices.size());

        for (TicketlinkNoticeDto notice : notices) {

            try {

                // 2. 공연 상세 정보 파싱
                TicketlinkNoticeDetailDto detail =
                        ticketlinkParser.parseNoticeDetail(notice);

                // 3. 공통 DTO 변환
                ConcertCollectionDto dto =
                        ticketlinkMapper.toCollectionDto(detail);

                // 4. DB 저장
                Integer concertId = saveService.save(dto);

                // 미연결 공연 아티스트 MBID 매칭
                artistLinkService.linkUnmatchedArtists(concertId);

                successCount++;

                log.info("티켓링크 공연 처리 성공: id={}, title={}",
                        concertId, dto.title());

            } catch (Exception e) {

                failCount++;

                log.error("티켓링크 공연 처리 실패: noticeId={}",
                        notice.noticeId(), e);
            }
        }

        log.info(
                "티켓링크 수집 종료: 전체={}, 성공={}, 실패={}",
                notices.size(), successCount, failCount
        );
    }

    public void collectNol() {

        String html = nolCrawler.fetchNoticeHtml();

        collectNol(html);
    }

    public void collectNol(String html) {

        int successCount = 0;
        int failCount = 0;

        // 1. 공연 공지 추출
        List<NolNoticeDto> notices =
                nolParser.parseNoticeList(html);

        log.info("NOL 공지 수집: {}건", notices.size());

        for (NolNoticeDto notice : notices) {

            try {

                // 2. 공통 DTO 변환
                ConcertCollectionDto dto =
                        nolMapper.toCollectionDto(notice);

                // 3. DB 저장
                Integer concertId = saveService.save(dto);

                // 미연결 공연 아티스트 MBID 매칭
                artistLinkService.linkUnmatchedArtists(concertId);

                successCount++;

                log.info(
                        "NOL 공연 처리 성공: id={}, title={}",
                        concertId, dto.title()
                );

            } catch (Exception e) {

                failCount++;

                log.error(
                        "NOL 공연 처리 실패: noticeId={}",
                        notice.id(), e
                );
            }
        }

        log.info(
                "NOL 수집 종료: 전체={}, 성공={}, 실패={}",
                notices.size(), successCount, failCount
        );
    }
}