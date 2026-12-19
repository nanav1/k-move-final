package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.mapper.MelonConcertMapper;
import com.jpoparchive.back.concert.mapper.TicketlinkConcertMapper;
import com.jpoparchive.back.external.melon.MelonTicketCrawler;
import com.jpoparchive.back.external.nol.NolConcertMapper;
import com.jpoparchive.back.external.nol.NolRscParser;
import com.jpoparchive.back.external.nol.NolTicketCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketParser;
import com.jpoparchive.back.external.yes24.Yes24ConcertMapper;
import com.jpoparchive.back.external.yes24.Yes24TicketCrawler;
import com.jpoparchive.back.external.yes24.Yes24TicketParser;
import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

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
    private final Yes24TicketCrawler yes24Crawler;
    private final Yes24TicketParser yes24Parser;
    private final Yes24ConcertMapper yes24Mapper;

    public Result collectMelon(int pageCount) {
        validatePageCount(pageCount);
        return collect(
                "MELON",
                melonCrawler.crawlNoticePages(pageCount),
                notice -> melonMapper.toCollectionDto(
                        melonCrawler.crawlNoticeDetail(notice.externalNoticeId())),
                notice -> notice.externalNoticeId()
        );
    }

    public Result collectTicketlink(int pageCount) {
        validatePageCount(pageCount);
        return collect(
                "TICKETLINK",
                ticketlinkCrawler.crawlNoticePages(pageCount),
                notice -> ticketlinkMapper.toCollectionDto(ticketlinkParser.parseNoticeDetail(notice)),
                notice -> notice.noticeId()
        );
    }

    public Result collectNol() {
        return collectNol(nolCrawler.fetchNoticeHtml());
    }

    public Result collectNol(String html) {
        return collect(
                "NOL",
                nolParser.parseNoticeList(html),
                nolMapper::toCollectionDto,
                notice -> notice.id()
        );
    }

    public Result collectYes24(int pageCount) {
        validatePageCount(pageCount);
        Map<String, Yes24NoticeDto> notices = new LinkedHashMap<>();

        for (int page = 1; page <= pageCount; page++) {
            String html = yes24Crawler.fetchNoticeList(page);
            for (Yes24NoticeDto notice : yes24Parser.parseNoticeList(html)) {
                notices.putIfAbsent(notice.externalNoticeId(), notice);
            }
        }

        return collect(
                "YES24",
                List.copyOf(notices.values()),
                notice -> {
                    String noticeHtml = yes24Crawler.fetchNoticeDetail(notice.externalNoticeId());
                    var detail = yes24Parser.parseNoticeDetail(noticeHtml);
                    if (!notice.externalNoticeId().equals(detail.noticeId())) {
                        throw new IllegalArgumentException("YES24 공지 번호가 일치하지 않습니다.");
                    }

                    if (detail.productId() == null) {
                        log.info("상품 링크가 없는 YES24 공지 건너뜀: noticeId={}",
                                notice.externalNoticeId());
                        return null;
                    }

                    String productHtml = yes24Crawler.fetchProductDetail(detail.productId());
                    return yes24Mapper.toCollectionDto(notice, detail, productHtml);
                },
                Yes24NoticeDto::externalNoticeId
        );
    }

    private <T> Result collect(
            String source, List<T> notices, Function<T, ConcertCollectionDto> mapper,
            Function<T, ?> noticeId
    ) {
        int inserted = 0;
        int updated = 0;
        int failed = 0;
        int skipped = 0;

        for (T notice : notices) {
            ConcertSaveService.SaveResult saved;
            try {
                ConcertCollectionDto dto = mapper.apply(notice);
                if (dto == null) {
                    skipped++;
                    continue;
                }
                saved = saveService.saveWithResult(dto);
            } catch (RuntimeException e) {
                failed++;
                log.warn("공연 저장 실패: source={}, noticeId={}", source, noticeId.apply(notice), e);
                continue;
            }

            if (saved.inserted()) {
                inserted++;
            } else {
                updated++;
            }

            try {
                artistLinkService.linkUnmatchedArtists(saved.concertId());
            } catch (RuntimeException e) {
                log.warn("아티스트 연결 실패: concertId={}", saved.concertId(), e);
            }
        }

        return new Result(notices.size() - skipped, inserted, updated, failed);
    }

    private void validatePageCount(int pageCount) {
        if (pageCount < 1) {
            throw new IllegalArgumentException("수집 페이지 수는 1 이상이어야 합니다.");
        }
    }

    public record Result(int collectedCount, int insertedCount, int updatedCount, int failedCount) {}
}