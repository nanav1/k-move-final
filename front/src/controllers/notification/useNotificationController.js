import { useState } from "react";


export function useNotificationController() {

    const [notifications, setNotifications] = useState([]);

    // 읽지 않은 알림 개수
    const unreadCount = notifications.filter(
        notification => !notification.isRead
    ).length;

    // 개별 알림 읽음 처리
    const markAsRead = (notificationId) => {
        setNotifications(prev =>
            prev.map(notification =>
                notification.id === notificationId
                    ? { ...notification, isRead: true }
                    : notification
            )
        );
    };

    // 전체 알림 읽음 처리
    const markAllAsRead = () => {
        setNotifications(prev =>
            prev.map(notification => ({
                ...notification,
                isRead: true
            }))
        );
    };

    return {
        notifications,
        unreadCount,
        markAsRead,
        markAllAsRead
    };
}