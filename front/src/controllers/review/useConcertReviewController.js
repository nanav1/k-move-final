import { useState, useEffect, useMemo } from "react";
import { useSearchParams } from "react-router-dom";

import {
    getConcertReviewTarget,
    createTrackGroups,
} from "../../models/review/concertReviewModel";


// SCR-008 공연 후기 작성 Controller
export function useConcertReviewController() {

    // URL 파라미터
    const [searchParams] = useSearchParams();

    const concertId = searchParams.get("concertId");
    const sessionId = searchParams.get("sessionId");


    // ========================================
    // 공연 정보
    // ========================================

    const [concert, setConcert] = useState(null);
    const [sessions, setSessions] = useState([]);
    const [setlist, setSetlist] = useState([]);

    const [selectedSessionIds, setSelectedSessionIds] =
        useState([]);


    // ========================================
    // 후기 작성 상태
    // ========================================

    const [title, setTitle] = useState("");
    const [content, setContent] = useState(null);
    const [isPublic, setIsPublic] = useState(false);


    // ========================================
    // 조회 상태
    // ========================================

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [preview, setPreview] = useState(false);
    const [retryCount, setRetryCount] = useState(0);


    // ========================================
    // 공연 정보 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadConcert() {

            setLoading(true);
            setError("");

            setConcert(null);
            setSessions([]);
            setSetlist([]);
            setSelectedSessionIds([]);
            setPreview(false);

            try {

                if (!concertId) {
                    throw new Error(
                        "공연 정보가 지정되지 않았습니다."
                    );
                }

                const result =
                    await getConcertReviewTarget(concertId);

                if (!active) return;

                if (result.pending) {
                    throw new Error(
                        "공연 정보를 아직 불러올 수 없습니다."
                    );
                }

                if (!result.concert) {
                    throw new Error(
                        "공연 정보를 찾을 수 없습니다."
                    );
                }

                setConcert(result.concert);
                setSessions(result.sessions);
                setSetlist(result.setlist);
                setPreview(result.preview);


                // URL에서 전달받은 관람 회차 확인
                const initialSession = result.sessions.find(
                    (session) =>
                        String(session.sessionId) === sessionId
                );

                // 유효한 회차라면 기본 선택
                setSelectedSessionIds(
                    initialSession
                        ? [String(initialSession.sessionId)]
                        : []
                );

            } catch (err) {

                if (!active) return;

                setError(
                    err.message ||
                    "공연 정보 조회에 실패했습니다."
                );

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadConcert();

        return () => {
            active = false;
        };

    }, [concertId, sessionId, retryCount]);


    // ========================================
    // 관람 회차 선택 및 해제
    // ========================================

    function toggleSession(id) {

        const targetId = String(id);

        // 선택 가능한 회차인지 확인
        const exists = sessions.some(
            (session) =>
                String(session.sessionId) === targetId
        );

        if (!exists) return;

        setSelectedSessionIds((previous) => {

            // 이미 선택된 회차라면 해제
            if (previous.includes(targetId)) {
                return previous.filter(
                    (id) => id !== targetId
                );
            }

            // 선택되지 않은 회차라면 추가
            return [...previous, targetId];
        });
    }


    // ========================================
    // 선택한 회차의 세트리스트
    // ========================================

    const trackGroups = useMemo(() => {

        return createTrackGroups(
            sessions,
            setlist,
            selectedSessionIds
        );

    }, [sessions, setlist, selectedSessionIds]);


    // ========================================
    // 공연 정보 재조회
    // ========================================

    function retry() {
        setRetryCount((previous) => previous + 1);
    }


    // ========================================
    // View에 전달할 상태 및 처리 함수
    // ========================================

    return {
        concertId,

        // 공연 정보
        concert,
        sessions,
        selectedSessionIds,
        toggleSession,
        trackGroups,

        // 후기 작성
        title,
        setTitle,
        content,
        setContent,
        isPublic,
        setIsPublic,

        // 조회 상태
        preview,
        loading,
        error,
        retry,
    };
}