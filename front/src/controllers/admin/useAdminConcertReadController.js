
import {
    useState,
    useEffect,
    useCallback,
    useMemo,
    useRef
} from "react";

import {
    useNavigate
} from "react-router-dom";

import {
    getAdminReadableSessions,
    getAdminSessionSetlist,
    getAdminConcertReviews
} from "../../models/admin/adminConcertReadModel";


// ========================================
// SCR-007 관리자 세트리스트 및 공개 후기 Controller
// ========================================

export function useAdminConcertReadController(data) {

    const navigate = useNavigate();

    const concertId =
        data?.concert?.concertId ?? null;


    // ========================================
    // 1. 실제 저장된 공연 회차
    // ========================================

    const sessions = useMemo(() =>

        getAdminReadableSessions(
            data?.sessions ?? []
        ),

        [data?.sessions]
    );


    // 공연 날짜 목록
    const dates = useMemo(() =>

        [...new Set(
            sessions.map(
                session => session.concertDate
            )
        )],

        [sessions]
    );


    // 선택된 공연 회차
    const [
        selectedSessionId,
        setSelectedSessionId
    ] = useState(null);


    // 현재 선택된 회차가 없으면 첫 번째 회차 사용
    const selectedSession =

        sessions.find(session =>

            session.sessionId === selectedSessionId

        ) ?? sessions[0] ?? null;


    const activeSessionId =
        selectedSession?.sessionId ?? null;

    const selectedDate =
        selectedSession?.concertDate ?? "";


    // 선택한 날짜의 회차 목록
    const availableSessions = sessions.filter(
        session =>
            session.concertDate === selectedDate
    );


    // ========================================
    // 2. 세트리스트 조회 상태
    // ========================================

    const [setlist, setSetlist] =
        useState([]);

    const [setlistLoading, setSetlistLoading] =
        useState(false);

    const [setlistError, setSetlistError] =
        useState("");

    const [loadedSetlistKey, setLoadedSetlistKey] =
        useState(null);

    const setlistRequestRef = useRef(null);

    const setlistKey =
        `${concertId}:${activeSessionId}`;


    // ========================================
    // 3. 공개 후기 조회 상태
    // ========================================

    const [reviews, setReviews] =
        useState([]);

    const [reviewLoading, setReviewLoading] =
        useState(false);

    const [reviewError, setReviewError] =
        useState("");

    const [reviewPartial, setReviewPartial] =
        useState(false);

    const [loadedConcertId, setLoadedConcertId] =
        useState(null);

    const reviewRequestRef = useRef(null);


    // ========================================
    // 4. 인증 오류 처리
    // ========================================

    const handleApiError = useCallback(error => {

        if (error.response?.status === 401) {

            navigate("/login", {
                replace: true
            });
        }

    }, [navigate]);


    // ========================================
    // 5. 회차별 세트리스트 조회
    // ========================================

    const loadSetlist = useCallback(async () => {

        setlistRequestRef.current?.abort();

        setSetlist([]);

        setSetlistError("");

        setLoadedSetlistKey(null);


        // 조회할 공연 또는 회차가 없는 경우
        if (
            concertId == null ||
            activeSessionId == null
        ) {

            setSetlistLoading(false);

            return;
        }


        const request = new AbortController();

        setlistRequestRef.current = request;

        setSetlistLoading(true);


        try {

            const items =
                await getAdminSessionSetlist(
                    concertId,
                    activeSessionId,
                    {
                        signal: request.signal
                    }
                );


            // 이전 회차 요청 결과 무시
            if (request.signal.aborted) {

                return;
            }

            setSetlist(items);

            setLoadedSetlistKey(setlistKey);

        } catch (error) {

            if (request.signal.aborted) {

                return;
            }

            handleApiError(error);

            setSetlistError(

                error.response?.data?.message ||

                error.message ||

                "세트리스트 조회에 실패했습니다."

            );

        } finally {

            if (!request.signal.aborted) {

                setSetlistLoading(false);

            }
        }

    }, [
        concertId,
        activeSessionId,
        setlistKey,
        handleApiError
    ]);


    // 공연 또는 선택 회차 변경 시 조회
    useEffect(() => {

        loadSetlist();

        return () => {

            setlistRequestRef.current?.abort();

        };

    }, [loadSetlist]);


    // ========================================
    // 6. 공개 공연 후기 조회
    // ========================================

    const loadReviews = useCallback(async () => {

        reviewRequestRef.current?.abort();

        setReviews([]);

        setReviewError("");

        setReviewPartial(false);

        setLoadedConcertId(null);


        // 저장된 공연이 없는 경우
        if (concertId == null) {

            setReviewLoading(false);

            return;
        }


        const request = new AbortController();

        reviewRequestRef.current = request;

        setReviewLoading(true);


        try {

            const result =
                await getAdminConcertReviews(
                    concertId,
                    {
                        signal: request.signal
                    }
                );

            if (request.signal.aborted) {

                return;
            }

            setReviews(result.items);

            setReviewPartial(result.partial);

            setLoadedConcertId(concertId);

        } catch (error) {

            if (request.signal.aborted) {

                return;
            }

            handleApiError(error);

            setReviewError(

                error.response?.data?.message ||

                error.message ||

                "공개 후기 조회에 실패했습니다."

            );

        } finally {

            if (!request.signal.aborted) {

                setReviewLoading(false);

            }
        }

    }, [
        concertId,
        handleApiError
    ]);


    // 공연 변경 시에만 후기 재조회
    useEffect(() => {

        setSelectedSessionId(null);

        loadReviews();

        return () => {

            reviewRequestRef.current?.abort();

        };

    }, [loadReviews]);


    // ========================================
    // 7. 공연 날짜 변경
    // ========================================

    function changeDate(date) {

        const session = sessions.find(
            item => item.concertDate === date
        );

        if (
            !session ||
            session.sessionId === activeSessionId
        ) {

            return;
        }

        setlistRequestRef.current?.abort();

        setSetlist([]);

        setSetlistError("");

        setSetlistLoading(true);

        setSelectedSessionId(
            session.sessionId
        );
    }


    // ========================================
    // 8. 공연 회차 변경
    // ========================================

    function changeSession(sessionId) {

        const session = availableSessions.find(
            item =>
                String(item.sessionId) ===
                String(sessionId)
        );

        if (
            !session ||
            session.sessionId === activeSessionId
        ) {

            return;
        }

        setlistRequestRef.current?.abort();

        setSetlist([]);

        setSetlistError("");

        setSetlistLoading(true);

        setSelectedSessionId(
            session.sessionId
        );
    }


    // ========================================
    // 9. View 데이터 반환
    // ========================================

    return {

        // 공연 날짜 및 회차
        dates,

        selectedDate,

        sessions: availableSessions,

        selectedSessionId: activeSessionId,

        changeDate,

        changeSession,


        // 세트리스트
        setlist:
            loadedSetlistKey === setlistKey
                ? setlist
                : [],

        setlistLoading,

        setlistError,

        loadSetlist,


        // 공개 공연 후기
        reviews:
            loadedConcertId === concertId
                ? reviews
                : [],

        reviewLoading,

        reviewError,

        reviewPartial:
            loadedConcertId === concertId &&
            reviewPartial,

        loadReviews

    };
}
