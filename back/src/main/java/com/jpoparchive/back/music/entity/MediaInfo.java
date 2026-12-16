package com.jpoparchive.back.music.entity;

// 발매판 디스크 구성 정보
public record MediaInfo(

        // 디스크 번호
        Integer discNo,

        // 디스크 형식 (CD, DVD, Digital Media 등)
        String format,

        // 디스크 수록곡 개수
        Integer trackCount

) {}