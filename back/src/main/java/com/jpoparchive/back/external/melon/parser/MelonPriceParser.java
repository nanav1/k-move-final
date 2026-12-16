package com.jpoparchive.back.external.melon.parser;

import com.jpoparchive.back.external.melon.dto.MelonSeatPriceDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.jpoparchive.back.external.melon.dto.MelonSeatPriceDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MelonPriceParser {

    private static final Logger log =
            LoggerFactory.getLogger(MelonPriceParser.class);

    public List<MelonSeatPriceDto> parseSeatPrices(String ticketPriceRaw) {

        List<MelonSeatPriceDto> seatPrices = new ArrayList<>();

        if (ticketPriceRaw == null || ticketPriceRaw.isBlank()) {
            return seatPrices;
        }

        Pattern pattern = Pattern.compile(
                "([^/|]*?)\\s*\\|?\\s*(\\d[\\d,]*)\\s*원"
        );

        Matcher matcher = pattern.matcher(ticketPriceRaw);

        while (matcher.find()) {

            String seatType = matcher.group(1)
                    .replaceFirst("^[,\\s]+", "")
                    .trim();

            try {
                Integer price = Integer.parseInt(
                        matcher.group(2).replace(",", "")
                );

                seatPrices.add(new MelonSeatPriceDto(
                        seatType.isBlank() ? null : seatType,
                        price
                ));

            } catch (NumberFormatException e) {
                log.warn("티켓 가격 파싱 실패: {}", matcher.group(2));
            }
        }

        return seatPrices;
    }
}
