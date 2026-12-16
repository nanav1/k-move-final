package com.jpoparchive.back.concert.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "concert_sessions")
@Getter
@Setter
@NoArgsConstructor
public class ConcertSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "session_id")
    private Integer sessionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @Column(name = "concert_date", nullable = false)
    private LocalDate concertDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_at")
    private LocalDateTime endAt;

    @Column(name = "venue_name", length = 255)
    private String venueName;

    @Column(length = 100)
    private String region;

    @Column(columnDefinition = "CHAR(2)")
    private String country;

    @Column(name = "external_venue_id", length = 100)
    private String externalVenueId;

    @Column(nullable = false, length = 20)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "protected_fields",
            nullable = false,
            columnDefinition = "JSON")
    private List<String> protectedFields = new ArrayList<>();
}