package com.jpoparchive.back.external.ticketlink;

import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TicketlinkPriceParser {

    private static final Pattern PRICE_PATTERN =
            Pattern.compile(
                    "([^/|]*?)\\s*(\\d[\\d,]*)\\s*(만원|원)"
            );

    public List<SeatPriceDto> parseSeatPrices(String text) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<SeatPriceDto> prices = new ArrayList<>();

        Matcher matcher = PRICE_PATTERN.matcher(text);

        while (matcher.find()) {

            String seatType = matcher.group(1)
                    .replaceFirst("^[\\s,]+", "")
                    .trim();

            if (seatType.isBlank()) {
                continue;
            }

            try {

                int price = Integer.parseInt(
                        matcher.group(2).replace(",", "")
                );

                String unit = matcher.group(3);

                // 만원 단위를 원 단위로 변환
                if ("만원".equals(unit)) {
                    price = Math.multiplyExact(price, 10000);
                }

                prices.add(new SeatPriceDto(seatType, price));

            } catch (NumberFormatException | ArithmeticException e) {
                continue;
            }
        }

        return prices.stream().distinct().toList();
    }
}