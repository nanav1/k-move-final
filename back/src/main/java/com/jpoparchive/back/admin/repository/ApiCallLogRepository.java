package com.jpoparchive.back.admin.repository;

import com.jpoparchive.back.admin.entity.ApiCallLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, Integer> {
}