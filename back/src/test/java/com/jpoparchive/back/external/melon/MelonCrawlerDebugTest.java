package com.jpoparchive.back.external.melon;

import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import com.jpoparchive.back.external.melon.parser.MelonPriceParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("크롤링 개발 및 HTML 구조 분석용")
class MelonCrawlerDebugTest {

    private final MelonDateParser dateParser =
            new MelonDateParser();

    private final MelonPriceParser priceParser =
            new MelonPriceParser();

    private final MelonTicketParser parser =
            new MelonTicketParser(dateParser, priceParser);

    private final MelonTicketCrawler crawler =
            new MelonTicketCrawler(parser);

    // 여러 공연 상세정보 분석
    @Test
    void multipleNoticeDetailTest() {



        List<MelonNoticeDto> notices =
                crawler.crawlNoticeList(1);

        assertFalse(notices.isEmpty());

        for (MelonNoticeDto notice : notices) {

            System.out.println("====================");
            System.out.println("공지 ID: " + notice.externalNoticeId());
            System.out.println("공지명: " + notice.noticeTitle());

            try {
                MelonNoticeDetailDto detail =
                        crawler.crawlNoticeDetail(
                                notice.externalNoticeId()
                        );

                System.out.println("공연명: " + detail.concertTitle());
                System.out.println("공연장소: " + detail.venue());
                System.out.println("출연진: " + detail.artists());
                System.out.println("공연회차: " + detail.sessions());
                System.out.println("티켓가격: " + detail.seatPrices());
                System.out.println("예매일정: " + detail.ticketSchedules());

            } catch (Exception e) {
                System.out.println("수집 실패: " + e.getMessage());
            }
        }
    }

    // 공연별 기본정보 구조 비교
    @Test
    void compareBasicInfoTest() {



        List<String> noticeIds = List.of(
                "13504",
                "13503",
                "13501",
                "13497",
                "13492"
        );

        for (String noticeId : noticeIds) {

            String html = crawler.fetchNoticeDetail(noticeId);

            Document document = Jsoup.parse(html);

            Element basicInfoElement = document
                    .selectFirst(".box_concert_time .data_txt");

            String basicInfo = basicInfoElement != null
                    ? basicInfoElement.wholeText()
                    : "기본정보 없음";

            System.out.println("====================");
            System.out.println("공지 ID: " + noticeId);
            System.out.println(basicInfo);
        }
    }

    // 예매 일정 HTML 분석
    @Test
    void ticketScheduleTest() {



        String html = crawler.fetchNoticeDetail("13505");

        Document document = Jsoup.parse(html);

        Elements types = document.select(
                ".schedule_info dt.tit_type"
        );

        for (Element type : types) {

            Element date = type.nextElementSibling();

            if (date == null || !date.is("dd.txt_date")) {
                continue;
            }

            String saleType = type.text();

            String startAt = date.ownText();

            System.out.println("====================");
            System.out.println("예매 종류: " + saleType);
            System.out.println("예매 시작일: " + startAt);
        }
    }

    // 기본정보 누락 분석
    @Test
    void missingBasicInfoTest() {



        List<String> noticeIds = List.of("13505", "13499");

        for (String noticeId : noticeIds) {

            String html = crawler.fetchNoticeDetail(noticeId);

            Document document = Jsoup.parse(html);

            Element basicInfo = document.selectFirst(
                    ".box_concert_time"
            );

            System.out.println("====================");
            System.out.println("공지 ID: " + noticeId);

            if (basicInfo == null) {
                System.out.println("기본정보 영역 없음");
            } else {
                System.out.println(basicInfo.outerHtml());
            }
        }
    }

    // 공연소개 영역 분석
    @Test
    void zeroBaseOneDetailTest() {




        String html = crawler.fetchNoticeDetail("13505");

        Document document = Jsoup.parse(html);

        Element concertInfo =
                document.selectFirst(".concert_info_txt");

        if (concertInfo == null) {
            System.out.println("공연소개 영역 없음");
        } else {
            System.out.println(concertInfo.wholeText());
        }
    }
}