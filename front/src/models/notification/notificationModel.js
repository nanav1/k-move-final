import {
    getNotifications,
    getUnreadNotificationCount,
    readNotification,
    readAllNotifications
} from "../../api/notificationApi";


// 공통 API 응답 검증
function requireSuccess(response) {

    if (!response?.success) {

        throw new Error(
            response?.message ||
            "알림 처리에 실패했습니다."
        );
    }

    return response.data;
}


// 알림 목록 조회
export async function getApiNotifications(page = 0) {

    const response = await getNotifications(page, 20);

    const data = requireSuccess(response);

    if (
        !Array.isArray(data?.items) ||
        !Number.isInteger(data.unreadCount) ||
        typeof data.hasMore !== "boolean"
    ) {

        throw new Error(
            "알림 응답 형식이 올바르지 않습니다."
        );
    }

    return data;
}


// 읽지 않은 알림 개수 조회
export async function getApiUnreadCount() {

    const response =
        await getUnreadNotificationCount();

    const data = requireSuccess(response);

    if (!Number.isInteger(data) || data < 0) {

        throw new Error(
            "알림 개수 형식이 올바르지 않습니다."
        );
    }

    return data;
}


// 개별 알림 읽음 처리
export async function markApiNotificationRead(
    notificationId
) {

    const response =
        await readNotification(notificationId);

    return requireSuccess(response);
}


// 전체 알림 읽음 처리
export async function markApiAllNotificationsRead() {

    const response =
        await readAllNotifications();

    return requireSuccess(response);
}


// 알림 유형별 제목
export function getNotificationTitle(notification) {

    if (notification.targetTitle) {

        return notification.targetTitle;
    }

    switch (notification.notificationType) {

        case "COMMENT":
            return "댓글 알림";

        case "CONCERT":
            return "공연 알림";

        case "TICKET":
            return "예매 알림";

        default:
            return "알림";
    }
}


// 알림 이동 경로
export function getNotificationPath(notification) {

    if (!notification.targetAvailable) {

        return null;
    }

    if (notification.reviewId) {

        return `/reviews/${notification.reviewId}`;
    }

    if (notification.concertId) {

        return `/concerts/${notification.concertId}`;
    }

    return null;
}