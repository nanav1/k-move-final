package com.jpoparchive.back.admin.entity;

import com.jpoparchive.back.member.entity.Member;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "admin_actions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAction {

    // 관리자 작업 이력 고유 번호
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "action_id")
    private Integer actionId;

    // 작업을 수행한 관리자
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Member admin;

    // 작업 종류
    @Column(name = "action_type",
            nullable = false, length = 50)
    private String actionType;

    // 작업 대상 종류
    @Column(name = "target_type",
            nullable = false, length = 50)
    private String targetType;

    // 작업 대상 식별자
    @Column(name = "target_id",
            nullable = false, length = 100)
    private String targetId;

    // 작업 내용 요약
    @Column(name = "action_summary",
            nullable = false,
            columnDefinition = "TEXT")
    private String actionSummary;

    // 작업 실행 시간
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;


    // 관리자 작업 이력 생성
    public AdminAction(

            Member admin,

            String actionType,

            String targetType,

            String targetId,

            String actionSummary
    ) {

        this.admin = admin;

        this.actionType = actionType;

        this.targetType = targetType;

        this.targetId = targetId;

        this.actionSummary = actionSummary;

        // 한국 표준시 기준 저장
        this.createdAt = LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );
    }
}