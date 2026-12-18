package com.jpoparchive.back.external.ticketlink;

import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DateTimeException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TicketlinkDateParser {

    private static final Pattern DATE_PATTERN =
            Pattern.compile(
                    "(\\d{4})년\\s*(\\d{1,2})월\\s*(\\d{1,2})일"
            );

    private static final Pattern TIME_PATTERN =
            Pattern.compile(
                    "(\\d{1,2})시(?:\\s*(\\d{1,2})분)?"
                            + "|(\\d{1,2}):(\\d{2})"
            );

    private static final Pattern DAY_PATTERN =
            Pattern.compile("^([월화수목금토일])\\s+(.+)$");

    private static final String WEEKDAYS = "월화수목금토일";

    public List<ConcertSessionDto> parseSessions(
            String period, String time) {

        if (period == null || time == null) {
            return List.of();
        }

        List<LocalDate> dates = parseDates(period);

        if (dates.isEmpty()) {
            return List.of();
        }

        // 복잡하거나 불명확한 일정은 제외
        if (time.contains("오전")
                || time.contains("오후")
                || time.contains("평일")
                || time.contains("주말")
                || time.contains("공휴일")
                || time.contains("휴연")
                || time.contains("쉼")) {

            return List.of();
        }

        // 단일 날짜 공연
        if (dates.size() == 1
                && !period.contains("~")
                && !period.contains("～")) {

            return parseSingleDate(dates.get(0), time);
        }

        // 여러 날짜에 걸친 공연
        if (dates.size() == 2) {

            return parseDateRange(
                    dates.get(0),
                    dates.get(1),
                    time
            );
        }

        return List.of();
    }

    private List<LocalDate> parseDates(String period) {

        List<LocalDate> dates = new ArrayList<>();

        Matcher matcher = DATE_PATTERN.matcher(period);

        while (matcher.find()) {

            try {
                dates.add(LocalDate.of(
                        Integer.parseInt(matcher.group(1)),
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(3))
                ));

            } catch (DateTimeException e) {
                return List.of();
            }
        }

        return dates;
    }

    private List<ConcertSessionDto> parseSingleDate(
            LocalDate date, String time) {

        List<ConcertSessionDto> sessions = new ArrayList<>();

        for (String part : time.split("/")) {

            String value = part.trim();

            Matcher dayMatcher = DAY_PATTERN.matcher(value);

            if (dayMatcher.matches()) {

                if (!getWeekday(date).equals(dayMatcher.group(1))) {
                    return List.of();
                }

                value = dayMatcher.group(2);
            }

            List<LocalTime> times = parseTimes(value);

            if (times.isEmpty()) {
                return List.of();
            }

            for (LocalTime startTime : times) {

                sessions.add(
                        new ConcertSessionDto(date, startTime)
                );
            }
        }

        return sessions.stream().distinct().toList();
    }

    private List<ConcertSessionDto> parseDateRange(
            LocalDate start,
            LocalDate end,
            String time) {

        List<ConcertSessionDto> sessions = new ArrayList<>();

        long days = ChronoUnit.DAYS.between(start, end);

        // 같은 요일이 반복되는 장기 공연은 보류
        if (days < 1 || days > 6) {
            return List.of();
        }

        for (String part : time.split("/")) {

            Matcher matcher = DAY_PATTERN.matcher(part.trim());

            if (!matcher.matches()) {
                return List.of();
            }

            String weekday = matcher.group(1);

            List<LocalTime> times = parseTimes(matcher.group(2));

            if (times.isEmpty()) {
                return List.of();
            }

            boolean matched = false;

            for (LocalDate date = start;
                 !date.isAfter(end);
                 date = date.plusDays(1)) {

                if (!getWeekday(date).equals(weekday)) {
                    continue;
                }

                matched = true;

                for (LocalTime startTime : times) {

                    sessions.add(
                            new ConcertSessionDto(date, startTime)
                    );
                }
            }

            if (!matched) {
                return List.of();
            }
        }

        return sessions.stream().distinct().toList();
    }

    private List<LocalTime> parseTimes(String text) {

        List<LocalTime> times = new ArrayList<>();

        for (String part : text.split(",", -1)) {

            Matcher matcher = TIME_PATTERN.matcher(part.trim());

            if (!matcher.matches()) {
                return List.of();
            }

            try {

                int hour;
                int minute;

                if (matcher.group(1) != null) {

                    hour = Integer.parseInt(matcher.group(1));

                    minute = matcher.group(2) == null
                            ? 0
                            : Integer.parseInt(matcher.group(2));

                } else {

                    hour = Integer.parseInt(matcher.group(3));
                    minute = Integer.parseInt(matcher.group(4));
                }

                times.add(LocalTime.of(hour, minute));

            } catch (DateTimeException e) {
                return List.of();
            }
        }

        return times;
    }

    private String getWeekday(LocalDate date) {

        int index = date.getDayOfWeek().getValue() - 1;

        return String.valueOf(WEEKDAYS.charAt(index));
    }
}