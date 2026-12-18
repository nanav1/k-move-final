package com.jpoparchive.back.admin.repository;

import com.jpoparchive.back.admin.entity.CollectionLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectionLogRepository extends JpaRepository<CollectionLog, Integer> {
    Slice<CollectionLog> findAllByOrderByStartedAtDescCollectionIdDesc(Pageable pageable);
}