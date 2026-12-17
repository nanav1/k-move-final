package com.jpoparchive.back.concert.dto;

// 외부 공연 DB 등록 결과
public record ExternalConcertImportResponse(

        Integer concertId,

        Integer sessionId,

        String setlistId

) {}