package com.jpoparchive.back.external.ticketlink.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketlinkListResponse(
        String code,
        String message,
        Result result
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(
            List<TicketlinkNoticeDto> result,
            Integer total
    ) {
    }
}