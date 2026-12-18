package com.jpoparchive.back.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "api_call_logs")
public class ApiCallLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "api_log_id")
    private Integer apiLogId;

    @Column(name = "api_name", nullable = false, length = 50)
    private String apiName;

    @Column(name = "called_at", nullable = false)
    private LocalDateTime calledAt;

    @Column(name = "success", nullable = false)
    private boolean success;

    protected ApiCallLog() {
    }

    public ApiCallLog(String apiName, LocalDateTime calledAt, boolean success) {
        this.apiName = apiName;
        this.calledAt = calledAt;
        this.success = success;
    }
}