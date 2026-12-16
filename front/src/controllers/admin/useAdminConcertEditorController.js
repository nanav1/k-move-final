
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
    getAdminConcert,
    saveAdminConcert,
    newConcert
} from "../../models/admin/adminConcertsModel";


// ========================================
// SCR-007 관리자 공연 등록·수정 Controller
// ========================================

export function useAdminConcertEditorController(
    mode,
    concertId
) {

    const navigate = useNavigate();

    const creating = mode === "create";


    // ========================================
    // 1. 화면 상태
    // ========================================

    const [data, setData] = useState(null);

    const [draft, setDraft] = useState(null);

    const [loading, setLoading] = useState(true);

    const [error, setError] = useState("");

    const [saving, setSaving] = useState(false);

    const [saveError, setSaveError] = useState("");

    const [notice, setNotice] = useState("");

    const [saveBlocked, setSaveBlocked] =
        useState(false);


    // 중복 저장 및 이전 응답 방지
    const lock = useRef(false);

    const readSequence = useRef(0);

    const routeSequence = useRef(0);


    // ========================================
    // 2. 인증 오류 처리
    // ========================================

    const handleApiError = useCallback(err => {

        if (err.response?.status === 401) {

            navigate("/login", {
                replace: true
            });
        }

    }, [navigate]);


    // ========================================
    // 3. 공연 상세 조회
    // ========================================

    const load = useCallback(async () => {

        const sequence =
            ++readSequence.current;

        setLoading(true);

        setError("");

        setSaveError("");

        setSaveBlocked(false);

        setData(null);

        setDraft(null);


        try {

            if (creating) {

                setDraft(newConcert());

            } else {

                const result =
                    await getAdminConcert(concertId);

                if (
                    sequence !== readSequence.current
                ) {
                    return;
                }

                setData(result);
            }

        } catch (err) {

            if (
                sequence !== readSequence.current
            ) {
                return;
            }

            handleApiError(err);

            setError(

                err.response?.data?.message ||

                err.message ||

                "공연 정보를 불러오지 못했습니다."

            );

        } finally {

            if (
                sequence === readSequence.current
            ) {

                setLoading(false);
            }
        }

    }, [
        creating,
        concertId,
        handleApiError
    ]);


    // ========================================
    // 4. 최초 화면 진입 및 대상 변경
    // ========================================

    useEffect(() => {

        routeSequence.current += 1;

        lock.current = false;

        setSaving(false);

        setNotice("");

        load();

        return () => {

            readSequence.current += 1;

            routeSequence.current += 1;
        };

    }, [load]);


    // ========================================
    // 5. 공연 정보 수정 시작
    // ========================================

    function startEdit() {

        if (
            !data ||
            lock.current ||
            saveBlocked
        ) {
            return;
        }

        const copy = structuredClone(data);

        // 수정한 정보를 보호하도록 기본 해제
        copy.concert.autoUpdate = false;

        setDraft(copy);

        setNotice("");

        setSaveError("");
    }


    // ========================================
    // 6. 공연 정보 수정 취소
    // ========================================

    function cancelEdit() {

        if (lock.current) return;

        setDraft(null);

        setSaveError("");

        if (saveBlocked) {

            load();
        }
    }


    // ========================================
    // 7. 충돌·저장 결과 확인 후 재조회
    // ========================================

    function reloadAfterConflict() {

        if (lock.current) return;

        const confirmed = window.confirm(
            "현재 편집 내용을 버리고 서버의 최신 공연 정보를 불러오시겠습니까?"
        );

        if (!confirmed) return;

        setNotice("");

        load();
    }


    // ========================================
    // 8. 공연 등록 및 수정
    // ========================================

    async function save(event) {

        event.preventDefault();

        if (
            lock.current ||
            !draft ||
            saveBlocked
        ) {
            return null;
        }


        // 전체 보호 해제 확인
        if (
            !creating &&
            draft.concert.autoUpdate
        ) {

            const confirmed = window.confirm(
                "자동 갱신을 허용하면 기존 공연, 회차 및 예매 정보의 모든 수정 보호가 해제됩니다. 계속하시겠습니까?"
            );

            if (!confirmed) return null;
        }


        const sequence =
            routeSequence.current;

        lock.current = true;

        setSaving(true);

        setSaveError("");

        setNotice("");


        try {

            const result =
                await saveAdminConcert(
                    draft,
                    creating ? null : data
                );


            // 화면 이동 후 이전 결과 무시
            if (
                sequence !== routeSequence.current
            ) {

                return null;
            }


            // 실제 저장된 공연 ID 검증
            const savedId = result?.concertId;

            if (
                !Number.isInteger(savedId) ||
                savedId <= 0 ||
                (
                    !creating &&
                    savedId !== data.concert.concertId
                )
            ) {

                setSaveBlocked(true);

                setSaveError(
                    "저장 응답의 공연 ID를 확인하지 못했습니다. 중복 저장을 방지하기 위해 서버의 등록 상태를 먼저 확인해주세요."
                );

                return null;
            }


            // 저장 요청 성공
            setDraft(null);

            setData(null);

            setSaveBlocked(true);

            setNotice(
                "공연 정보가 저장되었습니다."
            );


            // 신규 등록:
            // 반환된 ID의 상세 URL로 이동
            // 이동한 화면에서 GET 조회
            if (creating) {

                return savedId;
            }


            // 기존 수정:
            // 최신 editVersion을 포함한 상세 재조회
            // GET 실패 시 저장을 다시 실행하지 않음
            await load();

            return savedId;


        } catch (err) {

            if (
                sequence !== routeSequence.current
            ) {

                return null;
            }

            handleApiError(err);

            const status = err.response?.status;

            const code =
                err.response?.data?.code;


            // 동시 수정 또는 연결 데이터 충돌
            if (status === 409) {

                setSaveBlocked(true);

                setSaveError(
                    "공연 정보 변경 또는 연결 데이터 충돌이 발생했습니다. 현재 입력값은 유지됩니다. 최신 정보를 확인한 후 다시 수정해주세요."
                );


            // CSRF 검증 실패
            } else if (
                code === "INVALID_CSRF_TOKEN"
            ) {

                setSaveError(
                    "보안 토큰이 만료되었습니다. 저장 버튼을 다시 눌러주세요."
                );


            // 통신 실패 및 응답 유실 가능성
            } else if (
                (!err.response && err.request) ||
                status === 504
            ) {

                setSaveBlocked(true);

                setSaveError(
                    "저장 결과를 확인하지 못했습니다. 중복 저장 방지를 위해 서버의 실제 반영 여부를 먼저 확인해주세요."
                );


            // 일반 입력 오류 또는 서버 오류
            } else {

                setSaveError(

                    err.response?.data?.message ||

                    err.message ||

                    "공연 정보 저장에 실패했습니다."

                );
            }

            return null;

        } finally {

            if (
                sequence === routeSequence.current
            ) {

                lock.current = false;

                setSaving(false);
            }
        }
    }


    // ========================================
    // 9. View 데이터 반환
    // ========================================

    return {

        data,
        draft,
        setDraft,

        loading,
        error,

        saving,
        saveError,
        saveBlocked,
        notice,

        load,
        startEdit,
        cancelEdit,
        reloadAfterConflict,
        save

    };
}
