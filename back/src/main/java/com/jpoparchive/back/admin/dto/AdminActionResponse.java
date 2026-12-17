package com.jpoparchive.back.admin.dto;

import com.jpoparchive.back.admin.entity.AdminAction;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record AdminActionResponse(

        Integer actionId,

        Long adminId,

        String actionType,

        String targetType,

        String targetId,

        String actionSummary,

        String createdAt

) {

    // 명세서의 KST ISO 8601 일시 형식
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern(
                    "uuuu-MM-dd'T'HH:mm:ssXXX"
            );


    // Entity를 응답 DTO로 변환
    public static AdminActionResponse from(
            AdminAction action
    ) {

        return new AdminActionResponse(

                action.getActionId(),

                action.getAdmin() == null
                        ? null
                        : action.getAdmin().getId(),

                action.getActionType(),

                action.getTargetType(),

                action.getTargetId(),

                action.getActionSummary(),

                action.getCreatedAt()
                        .atOffset(ZoneOffset.ofHours(9))
                        .format(FORMATTER)
        );
    }


    // 관리자 작업 이력 목록
    public record ListResponse(

            List<AdminActionResponse> items,

            boolean hasMore

    ) {}
}