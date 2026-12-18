package com.jpoparchive.back.admin.dto;

import com.jpoparchive.back.admin.dto.AdminConcertUpdateRequest.ConcertInfo;
import com.jpoparchive.back.admin.dto.AdminConcertUpdateRequest.Session;
import com.jpoparchive.back.admin.dto.AdminConcertUpdateRequest.Ticket;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminConcertCreateRequest(
        @NotNull @Valid ConcertInfo concert,
        @NotNull Boolean autoUpdate,
        @NotNull List<@NotNull @Valid Session> sessions,
        @NotNull List<@NotNull @Valid Ticket> ticketSchedules,
        @NotNull @Size(max = 1) List<@NotNull @Valid Source> sources
) {
    public record Source(
            @NotBlank @Size(max = 50) String source,
            @NotBlank @Size(max = 2000) String sourceUrl
    ) {}
}