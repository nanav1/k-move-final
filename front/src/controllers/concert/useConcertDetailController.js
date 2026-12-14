import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    getConcertDetail,
    getSessionSetlist,
    canWriteReview
} from "../../models/concert/concertModel";

// 세트리스트 기본 표시 개수
const SETLIST_SIZE = 5;

// SCR-007 공연 상세 화면 Controller
export function useConcertDetailController() {

    // URL에서 공연 ID 가져오기
    const { concertId } = useParams();

    // 로그인 회원 정보
    const {
        user,
        isLoggedIn,
        loading: authLoading
    } = useAuth();

    const memberId = user?.id ?? null;

    // 공연 관련 데이터
    const [concert, setConcert] = useState(null);
    const [tickets, setTickets] = useState([]);
    const [sessions, setSessions] = useState([]);
    const [setlist, setSetlist] = useState([]);
    const [_reviews, setReviews] = useState([]);
    // 공연 날짜 및 회차 선택
    const [selectedDate, setSelectedDate] = useState("");
    const [selectedSessionId, setSelectedSessionId] = useState(null);

    // 세트리스트 더보기 상태
    const [showAll, setShowAll] = useState(false);

    // 테스트 및 API 연동 상태
    const [preview, setPreview] = useState(false);
    const [pending, setPending] = useState(false);

    // 로딩 및 오류 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);

    // 후기 탭
    const [tab, setTab] = useState(
        isLoggedIn ? "mine" : "others"
    );

    // 이전 로그인 상태
    const [prevAuth, setPrevAuth] = useState({
        isLoggedIn,
        memberId
    });

    // 로그인 상태 변경 시 기본 탭 초기화
    if (
        prevAuth.isLoggedIn !== isLoggedIn ||
        prevAuth.memberId !== memberId
    ) {
        setPrevAuth({ isLoggedIn, memberId });
        setTab(isLoggedIn ? "mine" : "others");
    }

    // ========================================
    // 공연 상세 정보 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadConcertDetail() {

            setLoading(true);
            setError("");
            setPending(false);
            setPreview(false);
            setConcert(null);
            setTickets([]);
            setSessions([]);
            setSetlist([]);
            setReviews([]);
            setSelectedDate("");
            setSelectedSessionId(null);
            setShowAll(false);

            try {

                const data = await getConcertDetail(concertId);

                if (active) {

                    setConcert(data.concert);
                    setTickets(data.tickets);
                    setSessions(data.sessions);
                    setSetlist(data.setlist);
                    setReviews(data.reviews);

                    setPreview(data.preview);
                    setPending(data.pending);

                    // 첫 번째 등록 회차 선택
                    if (data.sessions.length > 0) {

                        const first = data.sessions[0];

                        setSelectedDate(
                            first.concertDate.slice(0, 10)
                        );

                        setSelectedSessionId(first.sessionId);
                    }
                }

            } catch (err) {

                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "공연 정보 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadConcertDetail();

        return () => {
            active = false;
        };

    }, [concertId, retryCount]);


    // ========================================
    // 공연 날짜 및 회차 관리
    // ========================================

    // 중복 없는 공연 날짜 목록
    const dates = [
        ...new Set(
            sessions.map(session =>
                session.concertDate.slice(0, 10)
            )
        )
    ].sort();

    // 선택한 날짜의 공연 회차
    const filteredSessions = sessions.filter(session =>
        session.concertDate.slice(0, 10) === selectedDate
    );

    // 현재 선택한 회차
    const selectedSession = sessions.find(session =>
        session.sessionId === selectedSessionId
    ) ?? null;

    // 공연 날짜 변경
    function changeDate(date) {

        setSelectedDate(date);
        setShowAll(false);

        const firstSession = sessions.find(session =>
            session.concertDate.slice(0, 10) === date
        );

        setSelectedSessionId(
            firstSession?.sessionId ?? null
        );
    }

    // 공연 회차 변경
    function changeSession(sessionId) {

        const session = filteredSessions.find(item =>
            item.sessionId === sessionId
        );

        if (!session) return;

        setSelectedSessionId(session.sessionId);
        setShowAll(false);
    }


    // ========================================
    // 세트리스트 관리
    // ========================================

    const sessionSetlist = getSessionSetlist(
        setlist,
        selectedSessionId
    );

    // 화면에 표시할 세트리스트
    const visibleSetlist = showAll
        ? sessionSetlist
        : sessionSetlist.slice(0, SETLIST_SIZE);

    // 더보기 표시 여부
    const hasMore = sessionSetlist.length > SETLIST_SIZE;

    function toggleSetlist() {

        setShowAll(value => !value);
    }


    // ========================================
    // 후기 관리
    // ========================================

    // 선택한 회차의 후기 작성 가능 여부
    const reviewAvailable =
        !preview &&
        !pending &&
        canWriteReview(selectedSession);

    // API 연동 전까지 실제 후기 목록 조회 보류
    const visibleReviews = [];

    // 조회 재시도
    function retry() {

        setRetryCount(count => count + 1);
    }


    // ========================================
    // View에 데이터 전달
    // ========================================

    return {
        concert,
        tickets,

        dates,
        selectedDate,
        changeDate,

        sessions: filteredSessions,
        selectedSession,
        selectedSessionId,
        changeSession,

        setlist: visibleSetlist,
        showAll,
        hasMore,
        toggleSetlist,

        reviews: visibleReviews,
        tab,
        setTab,
        reviewAvailable,

        isLoggedIn,
        authLoading,

        preview,
        pending,
        loading,
        error,
        retry
    };
}