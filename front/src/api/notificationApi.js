import api from "./client";


// 알림 목록 조회
export async function getNotifications() {

    const response = await api.get(
        "/notifications"
    );

    return response.data;
}


// 미확인 알림 개수 조회
export async function getUnreadNotificationCount() {

    const response = await api.get(
        "/notifications/unread-count"
    );

    return response.data;
}


// 개별 알림 읽음 처리
export async function readNotification(notificationId) {

    const response = await api.patch(
        `/notifications/${notificationId}/read`
    );

    return response.data;
}


// 전체 알림 읽음 처리
export async function readAllNotifications() {

    const response = await api.patch(
        "/notifications/read-all"
    );

    return response.data;
}
