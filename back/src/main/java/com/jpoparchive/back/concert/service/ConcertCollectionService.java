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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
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

    private <T> Result collect(
            String source, List<T> notices, Function<T, ConcertCollectionDto> mapper,
            Function<T, ?> noticeId
    ) {
        int inserted = 0;
        int updated = 0;
        int failed = 0;

        for (T notice : notices) {
            ConcertSaveService.SaveResult saved;
            try {
                saved = saveService.saveWithResult(mapper.apply(notice));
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

        return new Result(notices.size(), inserted, updated, failed);
    }

    private void validatePageCount(int pageCount) {
        if (pageCount < 1) {
            throw new IllegalArgumentException("수집 페이지 수는 1 이상이어야 합니다.");
        }
    }

    public record Result(int collectedCount, int insertedCount, int updatedCount, int failedCount) {}
}