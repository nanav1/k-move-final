package com.jpoparchive.back.external.melon;

import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import com.jpoparchive.back.external.melon.parser.MelonPriceParser;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MelonTicketParserTest {

    private final MelonDateParser dateParser =
            new MelonDateParser();

    private final MelonPriceParser priceParser =
            new MelonPriceParser();

    private final MelonTicketParser parser =
            new MelonTicketParser(dateParser, priceParser);

    @Test
    void parseNoticeListTest() {

        String html = """
            <ul class="list_ticket_cont">
                <li>
                    <div class="link_consert">
                        <a class="tit"
                           href="./detail.htm?csoonId=13492">
                            홀로라이브 콘서트 티켓 오픈 안내
                        </a>
                    </div>

                    <div class="ticket_data">
                        <span class="date">
                            2026.12.18(금) 18:00
                        </span>
                    </div>

                    <a class="poster">
                        <img src="https://example.com/poster.jpg">
                    </a>

                    <dl class="register_info">
                        <dd class="txt_date">2026.12.10</dd>
                    </dl>
                </li>
            </ul>
            """;

        List<MelonNoticeDto> notices =
                parser.parseNoticeList(html);

        assertEquals(1, notices.size());

        MelonNoticeDto notice = notices.get(0);

        assertEquals("13492", notice.externalNoticeId());

        assertEquals(
                "홀로라이브 콘서트 티켓 오픈 안내",
                notice.noticeTitle()
        );

        assertEquals(
                "2026.12.18(금) 18:00",
                notice.ticketOpenDateRaw()
        );

        assertEquals(
                "https://ticket.melon.com/csoon/detail.htm?csoonId=13492",
                notice.originalUrl()
        );

        assertEquals(
                "https://example.com/poster.jpg",
                notice.imageUrl()
        );

        assertEquals("2026.12.10", notice.registeredDate());

        System.out.println(notice);
    }

    @Test
    void parseNoticeDetailTest() {

        String html = """
            <meta property="og:image"
                  content="https://example.com/poster.jpg">

            <ul class="list_schedule">
                <li>
                    <div class="tit_consert">홀로라이브 콘서트</div>

                    <dl class="schedule_info">
                        <dt class="tit_type">티켓오픈</dt>
                        <dd class="txt_date">
                            <span class="blit">:</span>
                            2026년 12월 18일 (금) 18:00
                        </dd>
                    </dl>
                </li>
            </ul>

            <ul class="list_artist">
                <li><span class="singer">AZKi</span></li>
                <li><span class="singer">진솔</span></li>
            </ul>

            <div class="box_concert_time">
                <div class="data_txt">
                    - 공연일시: 2027년 1월 23일(토) 17시<br>
                    - 공연장소: 여의도 KBS홀<br>
                    - 관람등급: 8세 이상 관람가<br>
                    - 관람시간: 약 150분<br>
                    - 티켓가격: VIP석 148,000원 / R석 108,000원
                </div>
            </div>
            """;

        MelonNoticeDetailDto detail =
                parser.parseNoticeDetail("13492", html);

        assertNotNull(detail);

        assertEquals("13492", detail.externalNoticeId());
        assertEquals("홀로라이브 콘서트", detail.concertTitle());
        assertEquals("여의도 KBS홀", detail.venue());
        assertEquals("8세 이상 관람가", detail.ageLimit());
        assertEquals("약 150분", detail.runningTime());

        assertEquals(List.of("AZKi", "진솔"), detail.artists());

        assertEquals(1, detail.sessions().size());
        assertEquals(
                LocalDate.of(2027, 1, 23),
                detail.sessions().get(0).concertDate()
        );
        assertEquals(
                LocalTime.of(17, 0),
                detail.sessions().get(0).startTime()
        );

        assertEquals(2, detail.seatPrices().size());
        assertEquals(148000, detail.seatPrices().get(0).price());
        assertEquals(108000, detail.seatPrices().get(1).price());

        assertEquals(1, detail.ticketSchedules().size());
        assertEquals(
                LocalDateTime.of(2026, 12, 18, 18, 0),
                detail.ticketSchedules().get(0).startAt()
        );

        System.out.println(detail);
    }

    @Test
    void parseMultipleTicketSchedulesTest() {

        String html = """
            <ul class="list_schedule">
                <li>
                    <div class="tit_consert">ZEROBASEONE 콘서트</div>

                    <dl class="schedule_info">
                        <dt class="tit_type">선예매</dt>
                        <dd class="txt_date">
                            <span class="blit">:</span>
                            2026년 12월 29일 (화) 20:00
                        </dd>

                        <dt class="tit_type">티켓오픈</dt>
                        <dd class="txt_date">
                            <span class="blit">:</span>
                            2026년 12월 30일 (수) 20:00
                        </dd>
                    </dl>
                </li>
            </ul>
            """;

        MelonNoticeDetailDto detail =
                parser.parseNoticeDetail("13505", html);

        assertEquals(2, detail.ticketSchedules().size());

        assertEquals(
                "선예매",
                detail.ticketSchedules().get(0).saleType()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 29, 20, 0),
                detail.ticketSchedules().get(0).startAt()
        );

        assertEquals(
                "티켓오픈",
                detail.ticketSchedules().get(1).saleType()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 30, 20, 0),
                detail.ticketSchedules().get(1).startAt()
        );

        System.out.println(detail.ticketSchedules());
    }

    @Test
    void parseMissingDetailDataTest() {

        String html = """
            <ul class="list_schedule">
                <li>
                    <div class="tit_consert">테스트 공연</div>
                </li>
            </ul>
            """;

        MelonNoticeDetailDto detail =
                parser.parseNoticeDetail("99999", html);

        assertNotNull(detail);

        assertEquals("테스트 공연", detail.concertTitle());

        assertNull(detail.venue());
        assertNull(detail.ageLimit());
        assertNull(detail.runningTime());

        assertTrue(detail.artists().isEmpty());
        assertTrue(detail.sessions().isEmpty());
        assertTrue(detail.seatPrices().isEmpty());
        assertTrue(detail.ticketSchedules().isEmpty());

        System.out.println(detail);
    }

    @Test
    void parseEmptyHtmlTest() {

        List<MelonNoticeDto> notices =
                parser.parseNoticeList("");

        assertTrue(notices.isEmpty());

        MelonNoticeDetailDto detail =
                parser.parseNoticeDetail("99999", "");

        assertNotNull(detail);

        assertTrue(detail.concertTitle().isBlank());

        assertNull(detail.venue());

        assertTrue(detail.artists().isEmpty());
        assertTrue(detail.sessions().isEmpty());
        assertTrue(detail.seatPrices().isEmpty());
        assertTrue(detail.ticketSchedules().isEmpty());

        System.out.println(notices);
        System.out.println(detail);
    }
}