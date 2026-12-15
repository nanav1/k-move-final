
import {
    useState,
    useEffect,
    useCallback,
    useRef
} from "react";

import {
    getAdminMembers,
    updateMemberStatus
} from "../../models/admin/adminUsersModel";


// SCR-018 관리자 회원 관리 Controller
export function useAdminUsersController() {

    // 회원 목록
    const [members, setMembers] = useState([]);

    // 검색어
    const [keyword, setKeyword] = useState("");
    const [searchKeyword, setSearchKeyword] = useState("");

    // 화면 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 회원 상태 변경 처리
    const [updatingId, setUpdatingId] = useState(null);

    // 중복 실행 방지
    const updateLock = useRef(false);


    // ========================================
    // 1. 회원 목록 조회
    // ========================================

    const loadMembers = useCallback(async (search = "") => {

        setLoading(true);
        setError("");

        try {

            const data = await getAdminMembers(search);

            setMembers(data);

        } catch {

            setError("회원 목록을 불러오지 못했습니다.");

        } finally {

            setLoading(false);

        }

    }, []);


    // 최초 조회 및 검색어 변경
    useEffect(() => {
        loadMembers(searchKeyword);
    }, [loadMembers, searchKeyword]);


    // ========================================
    // 2. 회원 검색
    // ========================================

    function handleSearch(event) {

        event.preventDefault();

        if (loading || updateLock.current) return;

        const search = keyword.trim();

        if (search === searchKeyword) {

            loadMembers(search);

        } else {

            setSearchKeyword(search);

        }
    }


    // ========================================
    // 3. 회원 이용 정지 및 해제
    // ========================================

    async function handleChangeStatus(member) {

        if (updateLock.current || loading) return;

        if (!["ACTIVE", "SUSPENDED"].includes(member.status)) {
            return;
        }

        const isActive = member.status === "ACTIVE";

        const nextStatus = isActive
            ? "SUSPENDED"
            : "ACTIVE";

        const message = isActive
            ? `${member.nickname} 회원의 이용을 정지하시겠습니까?\n기존 공개 기록은 유지됩니다.`
            : `${member.nickname} 회원의 이용 정지를 해제하시겠습니까?`;

        if (!window.confirm(message)) return;

        updateLock.current = true;
        setUpdatingId(member.id);

        try {

            await updateMemberStatus(
                member.id,
                nextStatus
            );

            await loadMembers(searchKeyword);

        } catch {

            window.alert(
                "회원 이용 상태 변경에 실패했습니다."
            );

        } finally {

            updateLock.current = false;
            setUpdatingId(null);

        }
    }


    // 조회 실패 시 재시도
    function handleRetry() {

        if (updateLock.current) return;

        loadMembers(searchKeyword);
    }


    return {
        members,
        keyword,
        setKeyword,

        loading,
        error,
        updatingId,

        handleSearch,
        handleChangeStatus,
        handleRetry
    };
}
