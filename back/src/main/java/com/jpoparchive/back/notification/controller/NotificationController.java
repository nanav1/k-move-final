package com.jpoparchive.back.notification.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.notification.dto.NotificationResponse;
import com.jpoparchive.back.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;


    // 알림 목록 조회
    @GetMapping
    public ApiResponse<NotificationResponse.ListResponse>
    getNotifications(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size
    ) {

        return ApiResponse.success(

                notificationService.getNotifications(

                        principal,

                        page,

                        size
                )
        );
    }


    // 읽지 않은 알림 개수
    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(

            @AuthenticationPrincipal
            MemberPrincipal principal
    ) {

        return ApiResponse.success(

                notificationService
                        .getUnreadCount(principal)
        );
    }


    // 특정 알림 읽음 처리
    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponse> markRead(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer notificationId
    ) {

        return ApiResponse.success(

                notificationService.markRead(

                        principal,

                        notificationId
                )
        );
    }


    // 모든 알림 읽음 처리
    @PatchMapping("/read-all")
    public ApiResponse<Integer> markAllRead(

            @AuthenticationPrincipal
            MemberPrincipal principal
    ) {

        return ApiResponse.success(

                notificationService.markAllRead(
                        principal
                )
        );
    }
}