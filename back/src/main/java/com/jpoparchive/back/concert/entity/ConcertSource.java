package com.jpoparchive.back.concert.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "concert_sources")
@Getter
@Setter
@NoArgsConstructor
public class ConcertSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "source_id")
    private Integer sourceId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @Column(name = "source_name", nullable = false, length = 50)
    private String sourceName;

    @Column(name = "external_notice_id", length = 100)
    private String externalNoticeId;

    @Column(name = "external_product_id", length = 100)
    private String externalProductId;

    @Column(name = "original_url",
            nullable = false,
            columnDefinition = "TEXT")
    private String originalUrl;

    @Column(name = "first_collected_at", nullable = false)
    private LocalDateTime firstCollectedAt;

    @Column(name = "last_collected_at", nullable = false)
    private LocalDateTime lastCollectedAt;
}