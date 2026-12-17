package com.jpoparchive.back.admin.repository;

import com.jpoparchive.back.admin.entity.AdminAction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

public interface AdminActionRepository
        extends JpaRepository<AdminAction, Integer> {

    // 관리자 작업 이력 최신순 조회
    @EntityGraph(attributePaths = "admin")
    Slice<AdminAction>
    findAllByOrderByCreatedAtDescActionIdDesc(

            Pageable pageable
    );
}