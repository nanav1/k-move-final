import { Popover } from "radix-ui";
import { Bell, BellOff } from "lucide-react";
import { useNavigate } from "react-router-dom";

import { useNotificationController } from "../controllers/notification/useNotificationController";

import "./NotificationDropdown.css";

export default function NotificationDropdown() {

    const navigate = useNavigate();

    const {
        notifications,
        unreadCount,
        markAsRead,
        markAllAsRead
    } = useNotificationController();

    // 알림 클릭
    const handleNotificationClick = (notification) => {

        markAsRead(notification.id);

        if (notification.concertId) {
            navigate(`/concerts/${notification.concertId}`);
        }
    };

    return (
        <Popover.Root>

            {/* 알림 버튼 */}
            <Popover.Trigger asChild>
                <button
                    type="button"
                    className="notification-button"
                    aria-label={`알림, 읽지 않은 알림 ${unreadCount}개`}
                >
                    <Bell size={24} />

                    {unreadCount > 0 && (
                        <span className="notification-badge">
                            {unreadCount > 99 ? "99+" : unreadCount}
                        </span>
                    )}
                </button>
            </Popover.Trigger>

            {/* 알림창 */}
            <Popover.Portal>
                <Popover.Content
                    className="notification-dropdown"
                    align="end"
                    sideOffset={12}
                >

                    {/* 알림창 상단 */}
                    <div className="notification-header">
                        <strong>알림</strong>

                        <button
                            type="button"
                            onClick={markAllAsRead}
                            disabled={unreadCount === 0}
                        >
                            모두 읽음
                        </button>
                    </div>

                    {/* 알림 목록 */}
                    <div className="notification-list">

                        {notifications.length === 0 ? (

                            <div className="notification-empty">
                                <BellOff size={32} />
                                <span>새로운 알림이 없습니다.</span>
                            </div>

                        ) : (

                            notifications.map(notification => (

                                <Popover.Close asChild key={notification.id}>
                                    <button
                                        type="button"
                                        className={`notification-item ${
                                            notification.isRead
                                                ? ""
                                                : "unread"
                                        }`}
                                        onClick={() =>
                                            handleNotificationClick(notification)
                                        }
                                    >
                                        <div className="notification-item-content">

                                            <strong>{notification.title}</strong>

                                            <p>{notification.message}</p>

                                            <time dateTime={notification.createdAt}>
                                                {new Date(notification.createdAt)
                                                    .toLocaleString("ko-KR")}
                                            </time>

                                        </div>

                                        {!notification.isRead && (
                                            <span className="notification-unread-dot" />
                                        )}

                                    </button>
                                </Popover.Close>

                            ))

                        )}

                    </div>

                </Popover.Content>
            </Popover.Portal>

        </Popover.Root>
    );
}