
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
    getAdminConcerts
} from "../../models/admin/adminConcertListModel";


// ========================================
// SCR-020 관리자 공연 관리 Controller
// ========================================

export function useAdminConcertsController() {

    const navigate = useNavigate();


    // ========================================
    // 1. 공연 목록 및 화면 상태
    // ========================================

    const [concerts, setConcerts] =
        useState([]);

    const [filter, setFilter] =
        useState("ALL");

    const [totalCount, setTotalCount] =
        useState(null);

    const [unlinkedCount, setUnlinkedCount] =
        useState(null);

    const [loading, setLoading] =
        useState(true);

    const [error, setError] =
        useState("");

    const [loadedFilter, setLoadedFilter] =
        useState(null);


    // 이전 조회 요청 관리
    const requestRef = useRef(null);


    // ========================================
    // 2. 공연 목록 조회
    // ========================================

    const loadConcerts = useCallback(async () => {

        // 이전 요청 취소
        requestRef.current?.abort();

        const request = new AbortController();

        requestRef.current = request;


        setLoading(true);
        setError("");


        try {

            const data = await getAdminConcerts(
                filter,
                {
                    signal: request.signal
                }
            );


            // 취소된 요청의 응답 무시
            if (request.signal.aborted) {
                return;
            }


            // 서버에서 반환한 목록 사용
            setConcerts(data.items);


            // 서버에서 반환한 집계값 사용
            setTotalCount(data.totalCount);

            setUnlinkedCount(data.unlinkedCount);

            setLoadedFilter(filter);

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


            // 관리자 권한 없음
            if (err.response?.status === 403) {

                setError(
                    "관리자 권한이 없습니다."
                );

                return;
            }


            setError(

                err.response?.data?.message ||

                "공연 목록을 불러오지 못했습니다."

            );

        } finally {

            if (!request.signal.aborted) {

                setLoading(false);

            }

        }

    }, [filter, navigate]);


    // ========================================
    // 3. 최초 진입 및 필터 변경
    // ========================================

    useEffect(() => {

        loadConcerts();

        return () => {

            requestRef.current?.abort();

        };

    }, [loadConcerts]);


    // ========================================
    // 4. 공연 목록 필터 변경
    // ========================================

    function changeFilter(nextFilter) {

        if (nextFilter === filter) return;

        requestRef.current?.abort();

        setLoading(true);

        setError("");

        setFilter(nextFilter);

    }


    // ========================================
    // 5. 공연 등록 화면 이동
    // ========================================

    function moveToCreate() {

        navigate("/admin/concerts/new");

    }


    // ========================================
    // 6. 공연 수정 화면 이동
    // ========================================

    function moveToEdit(concertId) {

        if (
            !Number.isInteger(concertId) ||
            concertId <= 0
        ) {
            return;
        }

        navigate(
            `/admin/concerts/${concertId}/edit`
        );

    }


    // ========================================
    // 7. View에 전달할 데이터 및 함수
    // ========================================

    return {

        concerts:
            loadedFilter === filter
                ? concerts
                : [],

        filter,

        setFilter: changeFilter,

        totalCount,

        unlinkedCount,

        loading,

        error,

        loadConcerts,

        moveToCreate,

        moveToEdit

    };
}
