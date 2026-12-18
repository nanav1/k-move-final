package com.jpoparchive.back.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "collection_logs")
public class CollectionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "collection_id")
    private Integer collectionId;

    @Column(name = "source_name", nullable = false, length = 50)
    private String sourceName;

    @Column(name = "collection_target", nullable = false, length = 100)
    private String collectionTarget;

    @Column(name = "run_type", nullable = false, length = 10)
    private String runType;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "collected_count", nullable = false)
    private int collectedCount;

    @Column(name = "inserted_count", nullable = false)
    private int insertedCount;

    @Column(name = "updated_count", nullable = false)
    private int updatedCount;

    @Column(nullable = false, length = 20)
    private String result;

    @Column(name = "error_summary", columnDefinition = "TEXT")
    private String errorSummary;

    protected CollectionLog() {}

    public CollectionLog(
            String sourceName, String runType, LocalDateTime startedAt, LocalDateTime endedAt,
            int collectedCount, int insertedCount, int updatedCount, String result, String errorSummary
    ) {
        this.sourceName = sourceName;
        this.collectionTarget = "CONCERT";
        this.runType = runType;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.collectedCount = collectedCount;
        this.insertedCount = insertedCount;
        this.updatedCount = updatedCount;
        this.result = result;
        this.errorSummary = errorSummary;
    }
}