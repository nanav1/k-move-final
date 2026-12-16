package com.jpoparchive.back.external.melon.parser;

import com.jpoparchive.back.external.melon.dto.MelonSeatPriceDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MelonPriceParserTest {

    private final MelonPriceParser priceParser =
            new MelonPriceParser();
    @Test
    void parseSinglePriceTest() {

        String raw = "VIP석 148,000원";

        List<MelonSeatPriceDto> prices =
                priceParser.parseSeatPrices(raw);

        assertEquals(1, prices.size());

        assertEquals("VIP석", prices.get(0).seatType());

        assertEquals(148000, prices.get(0).price());

        System.out.println(prices);
    }

    @Test
    void parseMultiplePricesTest() {

        String raw = "VIP석 148,000원 / R석 108,000원 / S석 90,000원";

        List<MelonSeatPriceDto> prices =
                priceParser.parseSeatPrices(raw);

        assertEquals(3, prices.size());

        assertEquals("VIP석", prices.get(0).seatType());
        assertEquals(148000, prices.get(0).price());

        assertEquals("R석", prices.get(1).seatType());
        assertEquals(108000, prices.get(1).price());

        assertEquals("S석", prices.get(2).seatType());
        assertEquals(90000, prices.get(2).price());

        System.out.println(prices);
    }

    @Test
    void parsePriceSeparatorsTest() {

        String raw = "VIP석 | 148,000원, R석 | 108,000원 / S석 | 90,000원";

        List<MelonSeatPriceDto> prices =
                priceParser.parseSeatPrices(raw);

        assertEquals(3, prices.size());

        assertEquals("VIP석", prices.get(0).seatType());
        assertEquals(148000, prices.get(0).price());

        assertEquals("R석", prices.get(1).seatType());
        assertEquals(108000, prices.get(1).price());

        assertEquals("S석", prices.get(2).seatType());
        assertEquals(90000, prices.get(2).price());

        System.out.println(prices);
    }

    @Test
    void parseMissingSeatTypeTest() {

        String raw = "77,000원";

        List<MelonSeatPriceDto> prices =
                priceParser.parseSeatPrices(raw);

        assertEquals(1, prices.size());

        assertNull(prices.get(0).seatType());

        assertEquals(77000, prices.get(0).price());

        System.out.println(prices);
    }

    @Test
    void parseEmptyPriceTest() {

        assertTrue(priceParser.parseSeatPrices(null).isEmpty());

        assertTrue(priceParser.parseSeatPrices("").isEmpty());

        assertTrue(priceParser.parseSeatPrices("가격 미정").isEmpty());
    }

    @Test
    void parsePriceOverflowTest() {

        String raw = "VIP석 9,999,999,999원";

        List<MelonSeatPriceDto> prices =
                priceParser.parseSeatPrices(raw);

        assertTrue(prices.isEmpty());

        System.out.println(prices);
    }
}