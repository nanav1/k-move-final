package com.jpoparchive.back.concert.entity;

import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ticket_sales", uniqueConstraints = @UniqueConstraint(
        name = "uq_ticket_sale_source_schedule",
        columnNames = {"concert_id", "vendor", "external_schedule_id"}
))
@Getter
@Setter
@NoArgsConstructor
public class TicketSale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_sale_id")
    private Integer ticketSaleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private ConcertSession session;

    @Column(name = "sale_type", length = 20)
    private String saleType;

    @Column(name = "start_at")
    private LocalDateTime startAt;

    @Column(name = "end_at")
    private LocalDateTime endAt;

    @Column(length = 100)
    private String vendor;

    @Column(name = "external_schedule_id", length = 100)
    private String externalScheduleId;

    @Column(name = "sale_url", columnDefinition = "TEXT")
    private String saleUrl;

    @Column(columnDefinition = "TEXT")
    private String conditions;

    @Column(nullable = false, length = 20)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<SeatPriceDto> prices;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "protected_fields",
            nullable = false,
            columnDefinition = "JSON")
    private List<String> protectedFields = new ArrayList<>();
}