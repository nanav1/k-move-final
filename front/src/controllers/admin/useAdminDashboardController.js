
import {
    useState,
    useEffect,
    useCallback,
    useRef
} from "react";

import {
    useNavigate
} from "react-router-dom";

import {
    getAdminDashboard,
    getCollectionLogs,
    getRecentActionLogs,
    executeManualCollection
} from "../../models/admin/adminDashboardModel";


// ========================================
// 공통 오류 메시지
// ========================================

function getErrorMessage(error, fallback) {

    return (
        error.response?.data?.message ||
        fallback
    );
}


// ========================================
// 독립 조회 상태 관리
// ========================================

function useDashboardSection(loader, onError) {

    const [state, setState] = useState({
        data: null,
        loading: true,
        error: ""
    });

    const requestRef = useRef(null);


    const reload = useCallback(async () => {

        requestRef.current?.abort();

        const request = new AbortController();

        requestRef.current = request;

        setState(previous => ({
            ...previous,
            loading: true,
            error: ""
        }));

        try {

            const data = await loader({
                signal: request.signal
            });

            if (request.signal.aborted) return;

            setState({
                data,
                loading: false,
                error: ""
            });

        } catch (error) {

            if (request.signal.aborted) return;

            onError(error);

            setState(previous => ({
                ...previous,
                loading: false,
                error: getErrorMessage(
                    error,
                    "데이터를 불러오지 못했습니다."
                )
            }));
        }

    }, [loader, onError]);


    useEffect(() => {

        reload();

        return () => {
            requestRef.current?.abort();
        };

    }, [reload]);


    return {
        ...state,
        reload
    };
}


// ========================================
// 초기 수집 조회 상태
// ========================================

const initialCollectionState = {
    items: null,
    page: 1,
    hasMore: false,
    running: null,
    loading: true,
    error: "",
    failures: 0
};


// ========================================
// SCR-017 관리자 대시보드 Controller
// ========================================

export function useAdminDashboardController() {

    const navigate = useNavigate();


    // 인증 만료 처리
    const handleApiError = useCallback(error => {

        if (error.response?.status === 401) {

            navigate("/login", {
                replace: true
            });
        }

    }, [navigate]);


    // 운영 현황
    const overview = useDashboardSection(
        getAdminDashboard,
        handleApiError
    );


    // 최근 작업 이력
    const actions = useDashboardSection(
        getRecentActionLogs,
        handleApiError
    );

    const reloadOverview = overview.reload;
    const reloadActions = actions.reload;


    // 수집 이력 상태
    const [collection, setCollection] =
        useState(initialCollectionState);

    const [submitting, setSubmitting] =
        useState(false);


    // 요청 및 실행 상태 관리
    const collectionRequestRef = useRef(null);

    const collectionLock = useRef(false);

    const mountedRef = useRef(false);

    const refreshAfterCollection = useRef(false);


    // ========================================
    // 수집 이력 조회
    // ========================================

    const loadCollectionLogs = useCallback(async (
        page = 1,
        resetFailures = false
    ) => {

        collectionRequestRef.current?.abort();

        const request = new AbortController();

        collectionRequestRef.current = request;

        setCollection(previous => ({
            ...previous,
            loading: true,

            failures: resetFailures
                ? 0
                : previous.failures
        }));

        try {

            const data = await getCollectionLogs(
                page,
                20,
                {
                    signal: request.signal
                }
            );

            if (request.signal.aborted) return;

            setCollection(previous => {

                const items = page === 1
                    ? data.items
                    : [
                        ...(previous.items ?? []),
                        ...data.items
                    ];

                // 동일 ID 중복 제거
                const uniqueItems = [
                    ...new Map(
                        items.map(item => [
                            item.id,
                            item
                        ])
                    ).values()
                ];

                return {
                    items: uniqueItems,
                    page,
                    hasMore: data.hasMore,
                    running: data.running,
                    loading: false,
                    error: "",
                    failures: 0
                };
            });


            // 수집 실행 감지
            if (data.running) {

                refreshAfterCollection.current =
                    true;

            } else if (
                refreshAfterCollection.current
            ) {

                // 수집 완료 후 운영 현황 및
                // 작업 이력 재조회
                refreshAfterCollection.current =
                    false;

                reloadOverview();
                reloadActions();
            }

        } catch (error) {

            if (request.signal.aborted) return;

            handleApiError(error);

            setCollection(previous => ({
                ...previous,

                // 서버 실행 상태 확인 불가
                running: null,

                loading: false,

                error: getErrorMessage(
                    error,
                    "수집 상태를 확인하지 못했습니다."
                ),

                failures:
                    previous.failures + 1
            }));
        }

    }, [
        handleApiError,
        reloadOverview,
        reloadActions
    ]);


    // ========================================
    // 최초 수집 이력 조회
    // ========================================

    useEffect(() => {

        mountedRef.current = true;

        loadCollectionLogs();

        return () => {

            mountedRef.current = false;

            collectionRequestRef.current?.abort();
        };

    }, [loadCollectionLogs]);


    // ========================================
    // 수집 상태 폴링
    // ========================================

    useEffect(() => {

        if (
            collection.loading ||
            submitting
        ) {
            return;
        }

        const shouldPoll =
            collection.running === true;

        const shouldRetry =
            collection.running === null &&
            collection.failures > 0 &&
            collection.failures <= 3;

        if (!shouldPoll && !shouldRetry) {
            return;
        }

        const timer = setTimeout(() => {

            loadCollectionLogs(1);

        }, 3000);

        return () => clearTimeout(timer);

    }, [
        collection.loading,
        collection.running,
        collection.failures,
        submitting,
        loadCollectionLogs
    ]);


    // ========================================
    // 수집 이력 더보기
    // ========================================

    function loadMoreCollectionLogs() {

        if (
            collection.loading ||
            !collection.hasMore ||
            submitting
        ) {
            return;
        }

        loadCollectionLogs(
            collection.page + 1
        );
    }


    // ========================================
    // 수집 이력 재시도
    // ========================================

    function retryCollectionLogs() {

        loadCollectionLogs(1, true);
    }


    // ========================================
    // 수동 수집 실행
    // ========================================

    async function handleManualCollection() {

        if (
            collectionLock.current ||
            collection.running !== false ||
            collection.loading
        ) {
            return;
        }

        const confirmed = window.confirm(
            "공연 정보 수집 작업을 실행하시겠습니까?"
        );

        if (!confirmed) return;

        collectionLock.current = true;

        setSubmitting(true);

        // 요청 결과 확인 전 실행 상태 잠금
        setCollection(previous => ({
            ...previous,
            running: null
        }));


        try {

            await executeManualCollection();

            if (!mountedRef.current) return;

            refreshAfterCollection.current =
                true;

            window.alert(
                "수집 요청이 접수되었습니다."
            );

        } catch (error) {

            if (!mountedRef.current) return;

            handleApiError(error);

            if (error.response?.status === 409) {

                refreshAfterCollection.current =
                    true;

                window.alert(
                    "이미 수집 작업이 실행 중입니다."
                );

            } else {

                // 응답 유실 가능성이 있으므로
                // 동일 POST를 자동 재전송하지 않음
                refreshAfterCollection.current =
                    true;

                window.alert(
                    getErrorMessage(
                        error,
                        "수집 요청 결과를 확인하지 못했습니다. 수집 상태를 다시 확인합니다."
                    )
                );
            }

        } finally {

            collectionLock.current = false;

            if (mountedRef.current) {

                await loadCollectionLogs(1, true);

                if (mountedRef.current) {
                    setSubmitting(false);
                }
            }
        }
    }


    // ========================================
    // 화면 상태 반환
    // ========================================

    return {

        overview,

        actions,

        collection,

        submitting,

        collecting:
            collection.running === true,

        collectionDisabled:
            submitting ||
            collection.loading ||
            collection.running !== false,

        handleManualCollection,

        retryCollectionLogs,

        loadMoreCollectionLogs
    };
}
