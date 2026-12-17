package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NolPriceParser {

    private static final Pattern PRICE_PATTERN =
            Pattern.compile(
                    "^(.+?)\\s+"
                            + "(\\d[\\d,]*)\\s*(만원|원)?"
                            + "(?:\\s*\\([^)]*\\))?$"
            );

    public List<SeatPriceDto> parseSeatPrices(String priceInfo) {

        if (priceInfo == null || priceInfo.isBlank()) {
            return List.of();
        }

        List<SeatPriceDto> prices = new ArrayList<>();

        String[] parts = priceInfo.split(
                "[/|]|,(?=\\s*[^\\d])"
        );

        for (String part : parts) {

            // 가격 범위는 변환하지 않음
            if (part.contains("~") || part.contains("～")) {
                continue;
            }

            Matcher matcher =
                    PRICE_PATTERN.matcher(part.trim());

            if (!matcher.matches()) {
                continue;
            }

            try {

                String seatType = matcher.group(1)
                        .replace("정가", "")
                        .trim();

                int price = Integer.parseInt(
                        matcher.group(2).replace(",", "")
                );

                if ("만원".equals(matcher.group(3))) {
                    price = Math.multiplyExact(price, 10000);
                }

                prices.add(
                        new SeatPriceDto(seatType, price)
                );

            } catch (NumberFormatException | ArithmeticException e) {
                continue;
            }
        }

        return prices.stream()
                .distinct()
                .toList();
    }
}