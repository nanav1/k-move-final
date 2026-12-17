package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NolDateParser {

    private static final Pattern DATE_PATTERN =
            Pattern.compile(
                    "(?:(\\d{4})[년.]\\s*)?"
                            + "(\\d{1,2})[월.]\\s*"
                            + "(\\d{1,2})(?:일|\\.)?"
            );

    private static final Pattern TIME_PATTERN =
            Pattern.compile(
                    "(?:(오전|오후|AM|PM)\\s*)?"
                            + "(\\d{1,2})"
                            + "(?::(\\d{2})|시(?:\\s*(\\d{1,2})분)?)?"
                            + "\\s*(AM|PM)?",
                    Pattern.CASE_INSENSITIVE
            );

    public List<ConcertSessionDto> parseSessions(
            String dateInfo,
            String startDate,
            String endDate
    ) {

        if (dateInfo == null || dateInfo.isBlank()
                || startDate == null || endDate == null) {
            return List.of();
        }

        if (dateInfo.matches(
                ".*(공휴일|평일|주말|공연 없음|휴연).*"
        )) {
            return List.of();
        }

        try {

            LocalDate start = LocalDate.parse(startDate);
            LocalDate end = LocalDate.parse(endDate);

            String text = dateInfo
                    .replaceAll("\\([^)]*\\)", "")
                    .replaceAll("[월화수목금토일]요일", "")
                    .trim();

            // 기간만으로 회차를 생성하지 않음
            if (text.contains("~") || text.contains("～")) {
                return List.of();
            }

            Matcher matcher = DATE_PATTERN.matcher(text);

            List<LocalDate> dates = new ArrayList<>();
            List<Integer> positions = new ArrayList<>();
            List<Integer> ends = new ArrayList<>();

            int year = start.getYear();

            while (matcher.find()) {

                if (matcher.group(1) != null) {
                    year = Integer.parseInt(matcher.group(1));
                }

                LocalDate date = LocalDate.of(
                        year,
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(3))
                );

                if (date.isBefore(start) || date.isAfter(end)) {
                    return List.of();
                }

                dates.add(date);
                positions.add(matcher.start());
                ends.add(matcher.end());
            }

            List<ConcertSessionDto> sessions =
                    new ArrayList<>();

            for (int i = 0; i < dates.size(); i++) {

                int next = i + 1 < dates.size()
                        ? positions.get(i + 1)
                        : text.length();

                String timeText = text.substring(
                        ends.get(i), next
                );

                Matcher timeMatcher =
                        TIME_PATTERN.matcher(timeText);

                while (timeMatcher.find()) {

                    LocalTime time = parseTime(timeMatcher);

                    if (time != null) {
                        sessions.add(
                                new ConcertSessionDto(
                                        dates.get(i), time
                                )
                        );
                    }
                }
            }

            return sessions.stream()
                    .distinct()
                    .toList();

        } catch (DateTimeException | NumberFormatException e) {
            return List.of();
        }
    }

    private LocalTime parseTime(Matcher matcher) {

        int hour = Integer.parseInt(matcher.group(2));
        int minute = 0;

        if (matcher.group(3) != null) {
            minute = Integer.parseInt(matcher.group(3));
        } else if (matcher.group(4) != null) {
            minute = Integer.parseInt(matcher.group(4));
        }

        String period = matcher.group(1) != null
                ? matcher.group(1)
                : matcher.group(5);

        if (period != null) {

            if (hour < 1 || hour > 12) {
                return null;
            }

            if (period.equals("오후")
                    || period.equalsIgnoreCase("PM")) {
                hour = hour % 12 + 12;
            } else {
                hour = hour % 12;
            }

        } else if (matcher.group(3) == null && hour < 13) {

            // 오전·오후가 불분명한 시간 제외
            return null;
        }

        return LocalTime.of(hour, minute);
    }
}