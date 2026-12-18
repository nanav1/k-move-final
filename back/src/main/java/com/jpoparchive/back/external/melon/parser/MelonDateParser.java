package com.jpoparchive.back.external.melon.parser;

import com.jpoparchive.back.external.melon.dto.MelonSessionDto;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import java.time.format.ResolverStyle;

@Component
public class MelonDateParser {
    private static final Logger log =
            LoggerFactory.getLogger(MelonDateParser.class);

    public List<MelonSessionDto> parseSessions(String concertDateRaw) {

        List<MelonSessionDto> sessions = new ArrayList<>();

        if (concertDateRaw == null || concertDateRaw.isBlank()) {
            return sessions;
        }

        Pattern datePattern = Pattern.compile(
                "(?:(\\d{4})년\\s*)?"
                        + "(\\d{1,2})월\\s*"
                        + "(\\d{1,2})일"
                        + "\\s*(?:\\([^)]*\\))?"
        );

        Pattern timePattern = Pattern.compile(
                "(?:(오전|오후)\\s*)?"
                        + "(\\d{1,2})"
                        + "(?:\\s*시(?:\\s*(\\d{1,2})분)?"
                        + "|:(\\d{2})"
                        + "|(?=\\s*(?:AM|PM)))"
                        + "\\s*(AM|PM)?",
                Pattern.CASE_INSENSITIVE
        );

        Matcher dateMatcher = datePattern.matcher(concertDateRaw);

        Integer year = null;

        while (dateMatcher.find()) {

            if (dateMatcher.group(1) != null) {
                year = Integer.parseInt(dateMatcher.group(1));
            }

            if (year == null) {
                continue;
            }

            int month = Integer.parseInt(dateMatcher.group(2));
            int day = Integer.parseInt(dateMatcher.group(3));

            LocalDate concertDate;

            try {
                concertDate = LocalDate.of(year, month, day);
            } catch (DateTimeException e) {
                log.warn("공연 날짜 파싱 실패: {}", concertDateRaw);
                continue;
            }

            int start = dateMatcher.end();

            Matcher nextDateMatcher =
                    datePattern.matcher(concertDateRaw);

            int end = nextDateMatcher.find(start)
                    ? nextDateMatcher.start()
                    : concertDateRaw.length();

            String timeText = concertDateRaw.substring(start, end);

            Matcher timeMatcher = timePattern.matcher(timeText);

            boolean foundTime = false;

            while (timeMatcher.find()) {

                String amPm = timeMatcher.group(1);

                int hour = Integer.parseInt(timeMatcher.group(2));

                int minute = 0;

                if (timeMatcher.group(3) != null) {
                    minute = Integer.parseInt(timeMatcher.group(3));

                } else if (timeMatcher.group(4) != null) {
                    minute = Integer.parseInt(timeMatcher.group(4));
                }

                String englishAmPm = timeMatcher.group(5);

                if (("오후".equals(amPm)
                        || "PM".equalsIgnoreCase(englishAmPm))
                        && hour < 12) {

                    hour += 12;
                }

                if (("오전".equals(amPm)
                        || "AM".equalsIgnoreCase(englishAmPm))
                        && hour == 12) {

                    hour = 0;
                }

                try {
                    LocalTime startTime = LocalTime.of(hour, minute);

                    sessions.add(new MelonSessionDto(concertDate, startTime));

                    foundTime = true;

                } catch (DateTimeException e) {
                    log.warn("공연 시간 파싱 실패: {}", timeText);
                }
            }

            if (!foundTime) {
                sessions.add(
                        new MelonSessionDto(concertDate, null)
                );
            }
        }

        return sessions;
    }

    public LocalDateTime parseTicketOpenDate(String ticketOpenDate) {

        if (ticketOpenDate == null || ticketOpenDate.isBlank()) {
            return null;
        }

        String cleanedTicketDate = ticketOpenDate
                .replaceFirst("^\\s*:", "")
                .replaceAll("\\([^)]*\\)", "")
                .replaceAll("\\s+", " ")
                .trim();

        DateTimeFormatter formatter = DateTimeFormatter
                .ofPattern("uuuu년 M월 d일 HH:mm")
                .withResolverStyle(ResolverStyle.STRICT);

        try {
            return LocalDateTime.parse(cleanedTicketDate, formatter);

        } catch (DateTimeParseException e) {

            log.warn("예매 일정 파싱 실패: {}", ticketOpenDate);

            return null;
        }
    }
}
