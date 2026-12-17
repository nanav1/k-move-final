package com.jpoparchive.back.external.nol.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NolTicketDateDto(

        @JsonProperty("ticket_date_id")
        Integer ticketDateId,

        @JsonProperty("ticket_open_date")
        String ticketOpenDate,

        @JsonProperty("ticket_open_type")
        Integer ticketOpenType,

        @JsonProperty("ticket_open_type_name")
        String ticketOpenTypeName,

        @JsonProperty("ticket_other_open_name")
        String ticketOtherOpenName

) {
}
