package com.jpoparchive.back.concert.util;

public class TicketTypeResolver {

    public static String resolve(String saleType) {

        if (saleType == null || saleType.isBlank()) {
            return null;
        }

        String type = saleType.replaceAll("\\s+", "");

        if (type.equals("PRESALE") || type.contains("선예매")) {
            return "PRESALE";
        }

        if (type.equals("GENERAL")
                || type.contains("일반예매")
                || type.equals("티켓오픈")) {
            return "GENERAL";
        }

        return "OTHER";
    }
}