
import {
    useState,
    useEffect,
    useCallback
} from "react";

import { useNavigate } from "react-router-dom";

import {
    getAdminConcerts,
    isLinked
} from "../../models/admin/adminConcertsModel";


// SCR-020 관리자 공연 관리 Controller
export function useAdminConcertsController() {

    const navigate = useNavigate();


    // ========================================
    // 1. 공연 목록 및 화면 상태
    // ========================================

    const [concerts, setConcerts] = useState([]);

    const [filter, setFilter] = useState("all");

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");


    // ========================================
    // 2. 공연 목록 조회
    // ========================================

    const loadConcerts = useCallback(async () => {

        setLoading(true);
        setError("");

        try {

            const data = await getAdminConcerts();

            setConcerts(data);

        } catch (err) {

            setError(
                err.message ||
                "공연 목록을 불러오지 못했습니다."
            );

        } finally {

            setLoading(false);

        }

    }, []);


    // 최초 화면 진입
    useEffect(() => {

        loadConcerts();

    }, [loadConcerts]);


    // ========================================
    // 3. 공연 연계 상태 필터
    // ========================================

    const filteredConcerts = concerts.filter(
        concert =>
            filter === "all" ||
            !isLinked(concert)
    );


    // 전체 공연 수
    const totalCount = concerts.length;


    // 미연계 공연 수
    const unlinkedCount = concerts.filter(
        concert => !isLinked(concert)
    ).length;


    // ========================================
    // 4. 공연 등록 화면 이동
    // ========================================

    function moveToCreate() {

        navigate("/admin/concerts/new");

    }


    // ========================================
    // 5. 공연 수정 화면 이동
    // ========================================

    function moveToEdit(concertId) {

        if (concertId == null) return;

        navigate(
            `/admin/concerts/${concertId}/edit`
        );

    }


    // ========================================
    // 6. View에 전달할 데이터 및 함수
    // ========================================

    return {

        concerts: filteredConcerts,

        filter,
        setFilter,

        totalCount,
        unlinkedCount,

        loading,
        error,
        loadConcerts,

        moveToCreate,
        moveToEdit

    };
}
