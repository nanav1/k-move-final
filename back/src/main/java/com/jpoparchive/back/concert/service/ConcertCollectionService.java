package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.mapper.MelonConcertMapper;
import com.jpoparchive.back.concert.mapper.TicketlinkConcertMapper;
import com.jpoparchive.back.concert.repository.ConcertSourceRepository;
import com.jpoparchive.back.external.melon.MelonConcertCatalogCrawler;
import com.jpoparchive.back.external.melon.MelonTicketCrawler;
import com.jpoparchive.back.external.nol.NolConcertCatalogCrawler;
import com.jpoparchive.back.external.nol.NolConcertMapper;
import com.jpoparchive.back.external.nol.NolRscParser;
import com.jpoparchive.back.external.nol.NolTicketCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkConcertCatalogCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketCrawler;
import com.jpoparchive.back.external.ticketlink.TicketlinkTicketParser;
import com.jpoparchive.back.external.yes24.Yes24ConcertMapper;
import com.jpoparchive.back.external.yes24.Yes24TicketCrawler;
import com.jpoparchive.back.external.yes24.Yes24TicketParser;
import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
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
    private final ConcertSourceRepository sourceRepository;
    private final MelonConcertCatalogCrawler melonCatalogCrawler;
    private final TicketlinkConcertCatalogCrawler ticketlinkCatalogCrawler;
    private final NolConcertCatalogCrawler nolCatalogCrawler;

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

    public Result collectMelonBackfill() {
        var products = melonCatalogCrawler.fetchUpcomingProducts();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        var noticeIds = sourceRepository.findUpcomingMelonNoticeIdsWithoutProductId(today);

        int failedLinks = 0;
        for (String noticeId : noticeIds) {
            try {
                var detail = melonCrawler.crawlNoticeDetail(noticeId);
                String productId = detail.externalProductId();
                if (productId == null) {
                    throw new IllegalStateException("멜론 공지에 상품 번호가 없습니다.");
                }
                saveService.linkExistingMelonProductId(noticeId, productId);
            } catch (RuntimeException e) {
                failedLinks++;
                log.warn("멜론 기존 공지 상품 ID 보완 실패: noticeId={}", noticeId, e);
            }
        }

        log.info("멜론 기존 공지 상품 ID 보완: 완료={}, 실패={}", noticeIds.size() - failedLinks, failedLinks);
        Result catalogResult = collectCatalog("MELON", products, melonMapper::toCollectionDto,
                MelonConcertCatalogCrawler.Product::productId);
        return new Result(
                catalogResult.collectedCount() + failedLinks,
                catalogResult.insertedCount(),
                catalogResult.updatedCount(),
                catalogResult.failedCount() + failedLinks
        );
    }

    public Result collectYes24Backfill() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        return collectCatalog("YES24", yes24Crawler.fetchCatalogProductIds(),
                id -> yes24Mapper.toCatalogDto(id, yes24Crawler.fetchProductDetail(id), today),
                Function.identity());
    }

    public Result collectTicketlinkBackfill() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        return collectCatalog("TICKETLINK", ticketlinkCatalogCrawler.fetchUpcomingProducts(today),
                product -> ticketlinkCatalogCrawler.toCatalogDto(product, today),
                TicketlinkConcertCatalogCrawler.Product::id);
    }

    public Result collectNolBackfill() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        return collectCatalog("NOL", nolCatalogCrawler.fetchUpcomingProducts(today),
                Function.identity(), ConcertCollectionDto::externalProductId);
    }

    private <T> Result collectCatalog(
            String source, List<T> products, Function<T, ConcertCollectionDto> mapper,
            Function<T, String> productId
    ) {
        int inserted = 0;
        int skipped = 0;
        int failed = 0;

        for (T product : products) {
            try {
                String id = productId.apply(product);
                if (!sourceRepository.findBySourceNameAndExternalProductId(source, id).isEmpty()) {
                    skipped++;
                    continue;
                }
                ConcertCollectionDto dto = mapper.apply(product);
                if (dto == null || !saveService.insertMissingFromCatalog(dto).inserted()) {
                    skipped++;
                    continue;
                }
                inserted++;
            } catch (RuntimeException e) {
                failed++;
                log.warn("공연 초기 수집 실패: source={}, prodId={}", source, productId.apply(product), e);
            }
        }

        log.info("공연 초기 수집 완료: source={}, 등록={}, 제외={}, 실패={}",
                source, inserted, skipped, failed);
        return new Result(products.size() - skipped, inserted, 0, failed);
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