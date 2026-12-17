package com.jpoparchive.back.external.nol.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NolNoticeDto(

        Integer id,

        String title,

        @JsonProperty("goods_code")
        String goodsCode,

        @JsonProperty("venue_name")
        String venueName,

        @JsonProperty("goods_poster_image_url")
        String goodsPosterImageUrl,

        @JsonProperty("goods_start_date")
        String goodsStartDate,

        @JsonProperty("goods_end_date")
        String goodsEndDate,

        @JsonProperty("goods_info")
        String goodsInfo,

        @JsonProperty("casting_info")
        String castingInfo,

        @JsonProperty("ticket_dates")
        List<NolTicketDateDto> ticketDates

) {
}