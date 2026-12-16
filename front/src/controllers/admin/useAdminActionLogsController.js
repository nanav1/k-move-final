
import {
    useState,
    useEffect,
    useCallback
} from "react";

import {
    getAdminActionLogs
} from "../../models/admin/adminActionLogsModel";


// 관리자 작업 이력 Controller
export function useAdminActionLogsController() {

    const [actionLogs, setActionLogs] = useState([]);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");


    // 관리자 작업 이력 조회
    const loadActionLogs = useCallback(async () => {

        setLoading(true);
        setError("");

        try {

            const data = await getAdminActionLogs();

            setActionLogs(data);

        } catch {

            setError("관리자 작업 이력을 불러오지 못했습니다.");

        } finally {

            setLoading(false);

        }

    }, []);


    // 최초 화면 진입
    useEffect(() => {

        loadActionLogs();

    }, [loadActionLogs]);


    return {
        actionLogs,
        loading,
        error,
        loadActionLogs
    };
}
