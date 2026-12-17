import { useState } from "react";
import { Popover } from "radix-ui";
import { Bell, BellOff } from "lucide-react";
import { useNavigate } from "react-router-dom";

import { useNotificationController } from
    "../controllers/notification/useNotificationController";

import {
    getNotificationTitle,
    getNotificationPath
} from "../models/notification/notificationModel";

import "./NotificationDropdown.css";


export default function NotificationDropdown() {

    const navigate = useNavigate();

    const [open, setOpen] = useState(false);

    const {

        notifications,

        unreadCount,

        loading,

        error,

        hasMore,

        refresh,

        loadMore,

        markAsRead,

        markAllAsRead

    } = useNotificationController();


    // 알림창 열기 및 최신 알림 조회
    function handleOpenChange(nextOpen) {

        setOpen(nextOpen);

        if (nextOpen) {

            refresh();
        }
    }


    // 알림 클릭
    async function handleNotificationClick(
        notification
    ) {

        if (!notification.isRead) {

            const success = await markAsRead(
                notification.notificationId
            );

            if (!success) return;
        }

        const path =
            getNotificationPath(notification);

        if (path) {

            setOpen(false);

            navigate(path);
        }
    }


    return (

        <Popover.Root
            open={open}
            onOpenChange={handleOpenChange}
        >

            {/* 알림 버튼 */}
            <Popover.Trigger asChild>

                <button
                    type="button"
                    className="notification-button"
                    aria-label={
                        `알림, 읽지 않은 알림 ${unreadCount}개`
                    }
                >

                    <Bell size={24} />

                    {unreadCount > 0 && (

                        <span className="notification-badge">

                            {unreadCount > 99
                                ? "99+"
                                : unreadCount}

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
                            disabled={
                                loading ||
                                unreadCount === 0
                            }
                        >
                            모두 읽음
                        </button>

                    </div>


                    {/* 알림 목록 */}
                    <div className="notification-list">

                        {error && (

                            <div className="notification-empty">

                                <span role="alert">
                                    {error}
                                </span>

                                <button
                                    type="button"
                                    onClick={refresh}
                                    disabled={loading}
                                >
                                    다시 시도
                                </button>

                            </div>
                        )}


                        {loading &&
                            notifications.length === 0 && (

                            <div className="notification-empty">

                                알림을 조회 중입니다.

                            </div>
                        )}


                        {!loading &&
                            !error &&
                            notifications.length === 0 && (

                            <div className="notification-empty">

                                <BellOff size={32} />

                                <span>
                                    새로운 알림이 없습니다.
                                </span>

                            </div>
                        )}


                        {notifications.map(notification => (

                            <button

                                key={
                                    notification.notificationId
                                }

                                type="button"

                                disabled={loading}

                                className={`notification-item ${
                                    notification.isRead
                                        ? ""
                                        : "unread"
                                }`}

                                onClick={() =>
                                    handleNotificationClick(
                                        notification
                                    )
                                }

                            >

                                <div className="notification-item-content">

                                    <strong>

                                        {getNotificationTitle(
                                            notification
                                        )}

                                    </strong>

                                    <p>
                                        {notification.content}
                                    </p>

                                    <time dateTime={
                                        notification.createdAt
                                    }>

                                        {new Date(
                                            notification.createdAt
                                        ).toLocaleString("ko-KR")}

                                    </time>

                                    {!notification.targetAvailable && (

                                        <span>
                                            이동할 수 없는 알림입니다.
                                        </span>

                                    )}

                                </div>

                                {!notification.isRead && (

                                    <span className="notification-unread-dot" />

                                )}

                            </button>

                        ))}


                        {/* 알림 더보기 */}
                        {hasMore && (

                            <div className="notification-more">

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={loadMore}
                                >

                                    {loading
                                        ? "조회 중..."
                                        : "알림 더보기"}

                                </button>

                            </div>

                        )}

                    </div>

                </Popover.Content>

            </Popover.Portal>

        </Popover.Root>
    );
}