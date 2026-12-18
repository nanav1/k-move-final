package com.jpoparchive.back.external.melon;

import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import com.jpoparchive.back.external.melon.parser.MelonPriceParser;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "RUN_CRAWLER_TEST",
        matches = "true"
)

class MelonTicketCrawlerTest {

    private final MelonDateParser dateParser = new MelonDateParser();

    private final MelonPriceParser priceParser = new MelonPriceParser();

    private final MelonTicketParser parser =
            new MelonTicketParser(dateParser, priceParser);

    private final MelonTicketCrawler crawler =
            new MelonTicketCrawler(parser);

    @Test
    void crawlNoticeListTest() {

        List<MelonNoticeDto> notices = crawler.crawlNoticeList(1);

        System.out.println("공지 개수: " + notices.size());

        for (MelonNoticeDto notice : notices) {
            System.out.println(notice);
        }

        assertFalse(notices.isEmpty());
    }

    @Test
    void paginationTest() {


        List<MelonNoticeDto> firstPage = crawler.crawlNoticeList(1);

        List<MelonNoticeDto> secondPage = crawler.crawlNoticeList(11);

        System.out.println("===== 첫 번째 페이지 =====");

        for (MelonNoticeDto notice : firstPage) {
            System.out.println(
                    notice.externalNoticeId() + " : "
                            + notice.noticeTitle()
            );
        }

        System.out.println("===== 두 번째 페이지 =====");

        for (MelonNoticeDto notice : secondPage) {
            System.out.println(
                    notice.externalNoticeId() + " : "
                            + notice.noticeTitle()
            );
        }

        assertFalse(firstPage.isEmpty());
        assertFalse(secondPage.isEmpty());

        assertNotEquals(
                firstPage.get(0).externalNoticeId(),
                secondPage.get(0).externalNoticeId()
        );
    }
    @Test
    void crawlNoticePagesTest() {


        List<MelonNoticeDto> notices = crawler.crawlNoticePages(3);

        System.out.println("전체 공지 개수: " + notices.size());

        for (MelonNoticeDto notice : notices) {
            System.out.println(
                    notice.externalNoticeId() + " : "
                            + notice.noticeTitle()
            );
        }

        assertFalse(notices.isEmpty());

        assertEquals(
                notices.size(),
                notices.stream()
                        .map(MelonNoticeDto::externalNoticeId)
                        .distinct()
                        .count()
        );
    }

    @Test
    void fetchNoticeDetailTest() {
        String html = crawler.fetchNoticeDetail("13492");

        System.out.println(html);

        assertNotNull(html);
        assertFalse(html.isBlank());
    }

    @Test
    void crawlNoticeDetailTest() {

        MelonNoticeDetailDto detail =
                crawler.crawlNoticeDetail("13492");

        System.out.println(detail);

        assertNotNull(detail);
        assertFalse(detail.concertTitle().isBlank());

        assertEquals(2, detail.sessions().size());
        assertEquals(4, detail.seatPrices().size());
        assertFalse(detail.ticketSchedules().isEmpty());
    }

}