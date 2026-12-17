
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
    getAdminActionLogsPage
} from "../../models/admin/adminActionLogsModel";


// ========================================
// 관리자 작업 이력 Controller
// ========================================

const PAGE_SIZE = 20;

export function useAdminActionLogsController() {

    const navigate = useNavigate();


    // ========================================
    // 1. 작업 이력 및 화면 상태
    // ========================================

    const [actionLogs, setActionLogs] =
        useState([]);

    const [page, setPage] =
        useState(1);

    const [hasMore, setHasMore] =
        useState(false);

    const [loading, setLoading] =
        useState(true);

    const [loadingMore, setLoadingMore] =
        useState(false);

    const [error, setError] =
        useState("");

    const [moreError, setMoreError] =
        useState("");


    // API 요청 및 중복 조회 관리
    const requestRef = useRef(null);

    const requestLock = useRef(false);


    // ========================================
    // 2. 관리자 작업 이력 조회
    // ========================================

    const fetchPage = useCallback(async (
        nextPage = 1
    ) => {

        const append = nextPage > 1;


        // 더보기 중복 요청 방지
        if (
            append &&
            requestLock.current
        ) {

            return;
        }


        // 이전 API 요청 취소
        requestRef.current?.abort();

        const request = new AbortController();

        requestRef.current = request;

        requestLock.current = true;


        // 조회 상태 초기화
        if (append) {

            setLoadingMore(true);

            setMoreError("");

        } else {

            setLoading(true);

            setLoadingMore(false);

            setError("");

            setMoreError("");

            setActionLogs([]);

            setPage(1);

            setHasMore(false);
        }


        try {

            // 실제 관리자 작업 이력 API 호출
            const result =
                await getAdminActionLogsPage(

                    nextPage,

                    PAGE_SIZE,

                    {
                        signal: request.signal
                    }

                );


            // 취소된 이전 요청 무시
            if (request.signal.aborted) {

                return;
            }


            // 기존 목록에 다음 페이지 추가
            setActionLogs(previous => {

                const items = append

                    ? [
                        ...previous,
                        ...result.items
                    ]

                    : result.items;


                // 동일 작업 이력 ID 중복 제거
                return [

                    ...new Map(

                        items.map(item => [
                            item.id,
                            item
                        ])

                    ).values()

                ];
            });


            // 서버 페이지 정보 사용
            setPage(nextPage);

            setHasMore(result.hasMore);

        } catch (err) {

            if (request.signal.aborted) {

                return;
            }


            // 로그인 세션 만료
            if (err.response?.status === 401) {

                navigate("/login", {
                    replace: true
                });

                return;
            }


            const message =

                err.response?.status === 403

                    ? "관리자 권한이 없습니다."

                    : err.response?.data?.message ||

                      err.message ||

                      "관리자 작업 이력을 불러오지 못했습니다.";


            // 더보기 실패 시 기존 목록 유지
            if (append) {

                setMoreError(message);

            } else {

                setError(message);
            }

        } finally {

            // 현재 요청만 조회 상태 해제
            if (!request.signal.aborted) {

                requestLock.current = false;

                setLoading(false);

                setLoadingMore(false);
            }
        }

    }, [navigate]);


    // ========================================
    // 3. 최초 페이지 조회
    // ========================================

    const loadActionLogs = useCallback(() => {

        return fetchPage(1);

    }, [fetchPage]);


    // ========================================
    // 4. 최초 화면 진입 및 요청 정리
    // ========================================

    useEffect(() => {

        loadActionLogs();

        return () => {

            requestRef.current?.abort();

            requestLock.current = false;
        };

    }, [loadActionLogs]);


    // ========================================
    // 5. 작업 이력 더보기
    // ========================================

    function loadMoreActionLogs() {

        if (

            loading ||

            loadingMore ||

            !hasMore ||

            requestLock.current

        ) {

            return;
        }

        fetchPage(page + 1);
    }


    // ========================================
    // 6. View 데이터 반환
    // ========================================

    return {

        actionLogs,

        page,

        hasMore,

        loading,

        loadingMore,

        error,

        moreError,

        loadActionLogs,

        loadMoreActionLogs

    };
}
