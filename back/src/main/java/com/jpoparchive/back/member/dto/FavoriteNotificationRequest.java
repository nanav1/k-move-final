package com.jpoparchive.back.member.dto;

import jakarta.validation.constraints.NotNull;

// 알림 설정 변경 요청
public record FavoriteNotificationRequest(

        @NotNull
        Boolean notificationEnabled

) {}