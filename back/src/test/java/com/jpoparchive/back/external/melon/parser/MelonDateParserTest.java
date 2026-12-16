package com.jpoparchive.back.external.melon.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import com.jpoparchive.back.external.melon.dto.MelonSessionDto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

class MelonDateParserTest {

    private final MelonDateParser dateParser =
            new MelonDateParser();
    @Test
    void parseSessionsTest() {

        String raw = "2027년 1월 23일(토) 17시 / 1월 24일(일) 14시";

        List<MelonSessionDto> sessions =
                dateParser.parseSessions(raw);

        assertEquals(2, sessions.size());

        assertEquals(
                LocalDate.of(2027, 1, 23),
                sessions.get(0).concertDate()
        );

        assertEquals(
                LocalTime.of(17, 0),
                sessions.get(0).startTime()
        );

        assertEquals(
                LocalDate.of(2027, 1, 24),
                sessions.get(1).concertDate()
        );

        assertEquals(
                LocalTime.of(14, 0),
                sessions.get(1).startTime()
        );

        System.out.println(sessions);
    }

    @Test
    void parseTicketOpenDateTest() {

        String raw = "2026년 12월 18일 (금) 18:00";

        LocalDateTime result =
                dateParser.parseTicketOpenDate(raw);

        assertEquals(
                LocalDateTime.of(2026, 12, 18, 18, 0),
                result
        );

        System.out.println(result);
    }

    @Test
    void parseTimeFormatsTest() {

        String raw = "2027년 2월 5일(금) 오후 7시 30분 / "
                + "2월 6일(토) 5:00PM(KST) / "
                + "2월 7일(일) 오전 10시";

        List<MelonSessionDto> sessions =
                dateParser.parseSessions(raw);

        assertEquals(3, sessions.size());

        assertEquals(
                LocalTime.of(19, 30),
                sessions.get(0).startTime()
        );

        assertEquals(
                LocalTime.of(17, 0),
                sessions.get(1).startTime()
        );

        assertEquals(
                LocalTime.of(10, 0),
                sessions.get(2).startTime()
        );

        System.out.println(sessions);
    }

    @Test
    void parseMissingTimeTest() {

        String raw = "2027년 2월 12일(금)";

        List<MelonSessionDto> sessions =
                dateParser.parseSessions(raw);

        assertEquals(1, sessions.size());

        assertEquals(
                LocalDate.of(2027, 2, 12),
                sessions.get(0).concertDate()
        );

        assertNull(sessions.get(0).startTime());

        System.out.println(sessions);
    }

    // 잘못된 날짜 테스트
    @Test
    void parseInvalidDateTest() {

        String raw = "2027년 2월 30일 17시";

        List<MelonSessionDto> sessions =
                dateParser.parseSessions(raw);

        assertTrue(sessions.isEmpty());

        System.out.println(sessions);
    }

    // 빈 데이터테스트
    @Test
    void parseEmptyDataTest() {

        assertTrue(dateParser.parseSessions(null).isEmpty());

        assertTrue(dateParser.parseSessions("").isEmpty());

        assertNull(dateParser.parseTicketOpenDate(null));

        assertNull(dateParser.parseTicketOpenDate(""));

        assertNull(dateParser.parseTicketOpenDate("날짜 미정"));
    }

    @Test
    void parseInvalidTicketOpenDateTest() {

        String raw = "2027년 2월 30일 18:00";

        LocalDateTime result =
                dateParser.parseTicketOpenDate(raw);

        assertNull(result);

        System.out.println(result);
    }
}