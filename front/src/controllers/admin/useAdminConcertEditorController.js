
import {
    useState,
    useEffect,
    useCallback,
    useRef
} from "react";

import {
    getAdminConcert,
    saveAdminConcert,
    newConcert
} from "../../models/admin/adminConcertsModel";


// SCR-007 관리자 공연 등록 및 수정 Controller
export function useAdminConcertEditorController(
    mode,
    concertId
) {

    const creating = mode === "create";


    // ========================================
    // 1. 공연 데이터 및 화면 상태
    // ========================================

    // 기존 공연 정보
    const [data, setData] = useState(null);

    // 수정 중인 공연 정보
    const [draft, setDraft] = useState(null);

    // 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 저장 상태
    const [saving, setSaving] = useState(false);
    const [saveError, setSaveError] = useState("");
    const [notice, setNotice] = useState("");

    // 중복 저장 방지
    const lock = useRef(false);


    // ========================================
    // 2. 공연 상세 정보 조회
    // ========================================

    const load = useCallback(async () => {

        setLoading(true);
        setError("");
        setSaveError("");
        setNotice("");

        setData(null);
        setDraft(null);

        try {

            // 신규 공연 등록 모드
            if (creating) {

                setDraft(newConcert());

            } else {

                // 기존 공연 상세 조회
                const result =
                    await getAdminConcert(concertId);

                setData(result);

            }

        } catch (err) {

            setError(
                err.message ||
                "공연 정보를 불러오지 못했습니다."
            );

        } finally {

            setLoading(false);

        }

    }, [creating, concertId]);


    // 최초 화면 진입
    useEffect(() => {

        load();

    }, [load]);


    // ========================================
    // 3. 공연 정보 수정 시작
    // ========================================

    function startEdit() {

        if (!data || lock.current) return;

        // 원본 데이터 복사
        const copy = structuredClone(data);

        // 관리자 수정 정보 보호를 위해
        // 자동 갱신 기본 해제
        copy.concert.autoUpdate = false;

        setDraft(copy);

        setNotice("");
        setSaveError("");

    }


    // ========================================
    // 4. 공연 정보 수정 취소
    // ========================================

    function cancelEdit() {

        if (lock.current) return;

        // 수정 데이터만 제거
        // 기존 공연 정보는 유지
        setDraft(null);

        setSaveError("");

    }


    // ========================================
    // 5. 공연 등록 및 수정 저장
    // ========================================

    async function save(event) {

        event.preventDefault();

        if (lock.current || !draft) return null;

        lock.current = true;

        setSaving(true);
        setSaveError("");
        setNotice("");

        try {

            const saved = await saveAdminConcert(
                draft,
                creating ? null : concertId
            );

            // 저장된 공연 정보 반영
            setData(saved);

            // 수정 모드 종료
            setDraft(null);

            setNotice(
                "Mock 저장 완료. 실제 서버에는 저장되지 않았습니다."
            );

            return saved.concert.concertId;

        } catch (err) {

            setSaveError(
                err.message ||
                "공연 정보 저장에 실패했습니다."
            );

            return null;

        } finally {

            lock.current = false;

            setSaving(false);

        }

    }


    // ========================================
    // 6. View에 전달할 데이터 및 함수
    // ========================================

    return {

        data,
        draft,
        setDraft,

        loading,
        error,

        saving,
        saveError,
        notice,

        load,
        startEdit,
        cancelEdit,
        save

    };
}
