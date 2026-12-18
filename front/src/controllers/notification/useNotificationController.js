import {
    useState,
    useEffect,
    useCallback,
    useRef
} from "react";

import {
    getApiNotifications,
    markApiNotificationRead,
    markApiAllNotificationsRead
} from "../../models/notification/notificationModel";


// 알림 Controller
export function useNotificationController() {

    const [notifications, setNotifications] =
        useState([]);

    const [unreadCount, setUnreadCount] =
        useState(0);

    const [page, setPage] =
        useState(0);

    const [hasMore, setHasMore] =
        useState(false);

    const [loading, setLoading] =
        useState(false);

    const [error, setError] =
        useState("");


    // 중복 요청 방지
    const busyRef = useRef(false);

    // 컴포넌트 활성 상태
    const mountedRef = useRef(false);


    // 공통 요청 처리
    const runTask = useCallback(async (task) => {

        if (busyRef.current) {

            return false;
        }

        busyRef.current = true;

        setLoading(true);
        setError("");

        try {

            await task();

            return mountedRef.current;

        } catch (err) {

            if (mountedRef.current) {

                setError(
                    err.response?.data?.message ||
                    err.message ||
                    "알림 처리에 실패했습니다."
                );
            }

            return false;

        } finally {

            busyRef.current = false;

            if (mountedRef.current) {

                setLoading(false);
            }
        }

    }, []);


    // 알림 페이지 조회
    const loadPage = useCallback(async (
        nextPage = 0
    ) => {

        const data =
            await getApiNotifications(nextPage);

        if (!mountedRef.current) return;


        if (nextPage === 0) {

            setNotifications(data.items);

        } else {

            setNotifications(prev => {

                const items = new Map(
                    prev.map(item => [
                        item.notificationId,
                        item
                    ])
                );

                for (const item of data.items) {

                    items.set(
                        item.notificationId,
                        item
                    );
                }

                return [...items.values()];
            });
        }

        setUnreadCount(data.unreadCount);
        setHasMore(data.hasMore);
        setPage(nextPage);

    }, []);


    // 최신 알림 조회
    const refresh = useCallback(() => {

        return runTask(
            () => loadPage(0)
        );

    }, [runTask, loadPage]);


    // 로그인 후 최초 알림 조회
    useEffect(() => {

        mountedRef.current = true;

        refresh();

        return () => {

            mountedRef.current = false;
        };

    }, [refresh]);


    // 알림 더보기
    function loadMore() {

        if (!hasMore) return;

        return runTask(
            () => loadPage(page + 1)
        );
    }


    // 개별 알림 읽음 처리
    function markAsRead(notificationId) {

        return runTask(async () => {

            await markApiNotificationRead(
                notificationId
            );

            await loadPage(0);
        });
    }


    // 전체 알림 읽음 처리
    function markAllAsRead() {

        return runTask(async () => {

            await markApiAllNotificationsRead();

            await loadPage(0);
        });
    }


    return {

        notifications,

        unreadCount,

        loading,

        error,

        hasMore,

        refresh,

        loadMore,

        markAsRead,

        markAllAsRead
    };
}