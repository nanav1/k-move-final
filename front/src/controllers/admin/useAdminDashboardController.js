
import {
    useState,
    useEffect,
    useCallback,
    useRef
} from "react";

import {
    getAdminDashboard,
    executeManualCollection
} from "../../models/admin/adminDashboardModel";


// SCR-017 관리자 대시보드 Controller
export function useAdminDashboardController() {

    // 대시보드 데이터
    const [dashboard, setDashboard] = useState(null);

    // 화면 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 수동 수집 상태
    const [collecting, setCollecting] = useState(false);

    // 중복 실행 방지
    const collectionLock = useRef(false);


    // 대시보드 조회
    const loadDashboard = useCallback(async () => {

        setLoading(true);
        setError("");

        try {
            const data = await getAdminDashboard();

            setDashboard(data);

        } catch {
            setError("운영 현황을 불러오지 못했습니다.");

        } finally {
            setLoading(false);
        }

    }, []);


    // 최초 화면 진입
    useEffect(() => {
        loadDashboard();
    }, [loadDashboard]);


    // 수동 수집 실행
    async function handleManualCollection() {

        if (collectionLock.current) return;

        const confirmed = window.confirm(
            "공연 정보 수집 작업을 실행하시겠습니까?"
        );

        if (!confirmed) return;

        collectionLock.current = true;
        setCollecting(true);

        try {
            const result = await executeManualCollection();

            window.alert(result.message);

            await loadDashboard();

        } catch {
            window.alert("수집 작업 실행에 실패했습니다.");

        } finally {
            collectionLock.current = false;
            setCollecting(false);
        }
    }


    return {
        dashboard,
        loading,
        error,
        collecting,
        loadDashboard,
        handleManualCollection
    };
}
