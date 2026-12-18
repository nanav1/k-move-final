
import { useState, useEffect, useRef } from "react";
import {
    useParams,
    useNavigate,
    useLocation
} from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    getConcertDetail,
    getSessionSetlist,
    getApiSessionSetlist,
    getApiConcertReviews,
    canWriteReview,
    importExternalConcert,
    resolveSetlistSong
} from "../../models/concert/concertModel";


// 세트리스트 기본 표시 개수
const SETLIST_SIZE = 5;


// SCR-007 공연 상세 화면 Controller
export function useConcertDetailController() {


    const navigate = useNavigate();
    const location = useLocation();

    // URL에서 공연 ID 및 외부 세트리스트 ID 가져오기
    const { concertId, setlistId } = useParams();

    const external = !!setlistId;
    const detailId = external ? setlistId : concertId;


    
    // 회원 인증 정보
    

    const {
        user,
        isLoggedIn,
        loading: authLoading
    } = useAuth();

    const memberId = user?.id ?? null;


    
    // 공연 상세 데이터
    

    const [concert, setConcert] = useState(null);
    const [tickets, setTickets] = useState([]);
    const [sessions, setSessions] = useState([]);

    // 상세 응답에 포함된 세트리스트
    const [detailSetlist, setDetailSetlist] = useState([]);

    const [
        setlistAvailability,
        setSetlistAvailability
    ] = useState(null);


    
    // 공연 날짜 및 회차 선택
    

    const [selectedDate, setSelectedDate] = useState("");
    const [selectedSessionId, setSelectedSessionId] = useState(null);


    const [resolvingSong, setResolvingSong] = useState(null);
    const [songResolveError, setSongResolveError] = useState("");

    const songResolveRequest = useRef(null);

    useEffect(() => {

        setResolvingSong(null);
        setSongResolveError("");

        return () => {
            songResolveRequest.current = null;
        };

    }, [detailId, selectedSessionId]);
        

    const canResolveSongs =
    concert?.artists?.length === 1 &&
    !!concert.artists[0]?.artistId &&
    !!concert.artists[0]?.name;

    async function openSetlistSong(song) {

        if (song.songId) {
            navigate(`/songs/${song.songId}`);
            return;
        }

        if (!canResolveSongs ||
            song.coverArtist ||
            !song.title ||
            songResolveRequest.current != null) {
            return;
        }

        const artist = concert.artists[0];
        const request = {};

        songResolveRequest.current = request;

        setResolvingSong(song.order);
        setSongResolveError("");

        try {

            const songId = await resolveSetlistSong(
                song.title,
                artist.artistId,
                artist.name
            );

            if (songResolveRequest.current !== request) {
                return;
            }

            if (songId) {

                navigate(`/songs/${songId}`);

            } else {

                // 자동 매칭 실패 시 일반 곡 검색 화면
                navigate(
                    `/search?type=song&query=${
                        encodeURIComponent(song.title)
                    }`
                );
            }

        } catch (error) {

            if (songResolveRequest.current === request) {
                setSongResolveError(
                    "곡 정보를 불러오지 못했습니다."
                );
            }

        } finally {

            if (songResolveRequest.current === request) {

                songResolveRequest.current = null;
                setResolvingSong(null);
            }
        }
    }

    // 세트리스트 상태
    

    const [setlist, setSetlist] = useState([]);
    const [showAll, setShowAll] = useState(false);
    const [setlistLoading, setSetlistLoading] = useState(false);
    const [setlistError, setSetlistError] = useState("");


    
    // 공연 후기 상태
    

    const [reviews, setReviews] = useState([]);
    const [reviewLoading, setReviewLoading] = useState(false);
    const [reviewError, setReviewError] = useState("");

    const [tab, setTab] = useState(
        isLoggedIn ? "mine" : "others"
    );

        // 외부 공연 등록 상태
    const [importing, setImporting] = useState(false);
    const [importError, setImportError] = useState("");

    const importRequestRef = useRef(null);


    
    // 테스트 및 API 연동 상태
    

    const [preview, setPreview] = useState(false);
    const [pending, setPending] = useState(false);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);


    
    // 로그인 상태 변경 시 후기 탭 초기화
    

    const [prevAuth, setPrevAuth] = useState({
        isLoggedIn,
        memberId
    });

    if (
        prevAuth.isLoggedIn !== isLoggedIn ||
        prevAuth.memberId !== memberId
    ) {
        setPrevAuth({ isLoggedIn, memberId });
        setTab(isLoggedIn ? "mine" : "others");
        setReviews([]);
    }


    // 다른 공연으로 이동하거나 회원이 변경되면
    // 이전 공연 등록 요청의 화면 처리 무효화
    useEffect(() => {

        setImporting(false);
        setImportError("");

        return () => {
            importRequestRef.current = null;
        };

    }, [detailId, memberId]);

    
    // 공연 상세 정보 조회
    

    useEffect(() => {

        if (authLoading || !detailId) return;

        let active = true;

        async function loadConcertDetail() {

            setLoading(true);
            setError("");
            setPending(false);
            setPreview(false);

            setConcert(null);
            setTickets([]);
            setSessions([]);

            setDetailSetlist([]);
            setSetlistAvailability(null);

            setSetlist([]);
            setReviews([]);

            setSelectedDate("");
            setSelectedSessionId(null);
            setShowAll(false);

            try {

                // 국내 DB 공연 또는 외부 공연 조회
                const data = await getConcertDetail(
                    detailId,
                    external
                );

                if (active) {

                    setConcert(data.concert);
                    setTickets(data.tickets);
                    setSessions(data.sessions);

                    setDetailSetlist(data.setlist);

                    setSetlistAvailability(
                        data.setlistAvailability ?? null
                    );

                    setPreview(data.preview);
                    setPending(data.pending);


                    // 첫 번째 확인된 회차 선택
                    const first = data.sessions.find(
                        session =>
                            session.concertDate &&
                            (
                                session.sessionId != null ||
                                session.sessionKey
                            )
                    );

                    if (first) {

                        setSelectedDate(
                            first.concertDate.slice(0, 10)
                        );

                        // 외부 공연은 sessionKey 사용
                        setSelectedSessionId(
                            first.sessionId ??
                            first.sessionKey
                        );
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

    }, [
        detailId,
        external,
        memberId,
        isLoggedIn,
        authLoading,
        retryCount
    ]);


    
    // 공연 날짜 및 회차 관리
    

    // 중복 없는 공연 날짜 목록
    const dates = [
        ...new Set(
            sessions
                .filter(session => session.concertDate)
                .map(session =>
                    session.concertDate.slice(0, 10)
                )
        )
    ].sort();


    // 선택한 날짜의 공연 회차
    const filteredSessions = sessions.filter(session =>

        session.concertDate?.slice(0, 10) === selectedDate

    );


    // 현재 선택한 회차
    const selectedSession = sessions.find(session =>

        (session.sessionId ?? session.sessionKey) ===
        selectedSessionId

    ) ?? null;


    // 실제 DB 식별자
    const dbConcertId = concert?.concertId ?? null;

    const dbSessionId =
        selectedSession?.sessionId ?? null;

    const sessionKey =
        selectedSession?.sessionKey ?? null;


    // 공연 날짜 변경
    function changeDate(date) {

        setSelectedDate(date);
        setShowAll(false);

        const firstSession = sessions.find(session =>

            session.concertDate?.slice(0, 10) === date

        );

        setSelectedSessionId(
            firstSession?.sessionId ??
            firstSession?.sessionKey ??
            null
        );
    }


    // 공연 회차 변경
    function changeSession(sessionId) {

        const session = filteredSessions.find(item =>

            (item.sessionId ?? item.sessionKey) ===
            sessionId

        );

        if (!session) return;

        setSelectedSessionId(
            session.sessionId ?? session.sessionKey
        );

        setShowAll(false);
    }


    
    // 선택한 회차의 세트리스트 조회
    

    useEffect(() => {

        let active = true;

        setSetlist([]);
        setSetlistError("");
        setSetlistLoading(false);

        if (
            loading ||
            pending ||
            !concert ||
            selectedSessionId == null
        ) {
            return;
        }


        // 개발 환경 테스트 데이터
        if (preview) {

            setSetlist(
                getSessionSetlist(
                    detailSetlist,
                    selectedSessionId
                )
            );

            return;
        }


        // 외부 상세 응답에 세트리스트가 포함된 경우
        if (external && setlistAvailability != null) {

            if (setlistAvailability === "UNAVAILABLE") {

                setSetlistError(
                    "세트리스트를 불러올 수 없습니다."
                );

                return;
            }

            if (setlistAvailability === "NOT_FOUND") {
                return;
            }

            const results = detailSetlist.filter(item =>

                (
                    dbSessionId != null &&
                    item.sessionId === dbSessionId
                ) ||
                (
                    sessionKey != null &&
                    item.sessionKey === sessionKey
                )

            );

            setSetlist(
                [...results].sort(
                    (a, b) => a.order - b.order
                )
            );

            return;
        }


        // 실제 DB 식별자가 없는 외부 공연
        if (
            dbConcertId == null ||
            dbSessionId == null
        ) {

            if (external) {
                setSetlistError(
                    "외부 세트리스트 정보를 확인할 수 없습니다."
                );
            }

            return;
        }


        // 내부 공연 회차별 세트리스트 조회
        async function loadSetlist() {

            setSetlistLoading(true);

            try {

                const data = await getApiSessionSetlist(
                    dbConcertId,
                    dbSessionId
                );

                if (active) {

                    setSetlist(
                        [...data].sort(
                            (a, b) => a.order - b.order
                        )
                    );

                }

            } catch (err) {

                if (active) {

                    setSetlistError(
                        err.response?.data?.message ||
                        err.message ||
                        "세트리스트 조회에 실패했습니다."
                    );

                }

            } finally {

                if (active) {
                    setSetlistLoading(false);
                }

            }
        }

        loadSetlist();

        return () => {
            active = false;
        };

    }, [
        concert,
        dbConcertId,
        dbSessionId,
        sessionKey,
        selectedSessionId,
        detailSetlist,
        setlistAvailability,
        external,
        preview,
        pending,
        loading,
        retryCount
    ]);


    
    // 세트리스트 더보기 관리
    

    const visibleSetlist = showAll
        ? setlist
        : setlist.slice(0, SETLIST_SIZE);

    const hasMore =
        setlist.length > SETLIST_SIZE;


    function toggleSetlist() {

        setShowAll(value => !value);

    }


    // 내부 DB 공연 여부
    const storedConcert =
        dbConcertId != null &&
        dbSessionId != null;


    // 등록 가능한 외부 공연 여부
    const importableConcert =
        external &&
        !!setlistId &&
        selectedSession?.status === "ENDED";


    // 공연 후기 작성 가능 여부
    const reviewAvailable =
        !preview &&
        !pending &&
        !loading &&
        !error &&
        canWriteReview(selectedSession) &&
        (
            storedConcert ||
            importableConcert
        );


    // 공연 후기 작성 화면 이동
    async function writeReview() {

        // 후기 작성 가능 여부 확인
        if (!reviewAvailable || authLoading) {
            return;
        }


        // 중복 요청 방지
        if (importRequestRef.current != null) {
            return;
        }


        // 비회원은 로그인 화면으로 이동
        if (!isLoggedIn) {

            navigate("/login", {
                state: {
                    from: location
                }
            });

            return;
        }


        // 기존 등록 오류 초기화
        setImportError("");


        // 1. 이미 DB에 등록된 공연
        if (storedConcert) {

            navigate(
                `/reviews/concert/write` +
                `?concertId=${dbConcertId}` +
                `&sessionId=${dbSessionId}`
            );

            return;
        }


        // 2. 아직 등록되지 않은 외부 공연
        if (!importableConcert) {
            return;
        }


        // 현재 등록 요청 식별
        const request = {};

        importRequestRef.current = request;

        setImporting(true);


        try {

            // 외부 공연 DB 등록
            const result =
                await importExternalConcert(setlistId);


            // 페이지 이동 등으로 무효화된 요청
            if (importRequestRef.current !== request) {
                return;
            }


            // 등록된 내부 식별자로 후기 작성 화면 이동
            navigate(
                `/reviews/concert/write` +
                `?concertId=${result.concertId}` +
                `&sessionId=${result.sessionId}`
            );


        } catch (err) {

            if (importRequestRef.current === request) {

                setImportError(
                    err.response?.data?.message ||
                    err.message ||
                    "공연 정보를 등록하지 못했습니다."
                );
            }


        } finally {

            if (importRequestRef.current === request) {

                importRequestRef.current = null;

                setImporting(false);
            }
        }
    }

    // 종료된 공연 또는 종료된 회차 존재 여부
    const hasEndedSession = sessions.some(session =>

        session?.confirmed === true &&
        session?.status === "ENDED"

    );

    const endedConcert =
        concert?.status === "ENDED" ||
        hasEndedSession;


    
    // 공연 후기 목록 조회
    

    useEffect(() => {

        let active = true;

        setReviews([]);
        setReviewError("");
        setReviewLoading(false);


        // 조회할 수 없는 경우
        if (
            authLoading ||
            loading ||
            preview ||
            pending ||
            !endedConcert ||
            dbConcertId == null
        ) {
            return;
        }


        // 비회원은 자신의 후기 조회 불가
        if (tab === "mine" && !isLoggedIn) {
            return;
        }


        async function loadReviews() {

            setReviewLoading(true);

            try {

                // mine: 나의 후기
                // others: 다른 사용자의 공개 후기
                const data = await getApiConcertReviews(
                    dbConcertId,
                    tab
                );

                if (active) {
                    setReviews(data);
                }

            } catch (err) {

                if (active) {

                    setReviewError(
                        err.response?.data?.message ||
                        err.message ||
                        "공연 후기 조회에 실패했습니다."
                    );

                }

            } finally {

                if (active) {
                    setReviewLoading(false);
                }

            }
        }

        loadReviews();

        return () => {
            active = false;
        };

    }, [
        dbConcertId,
        tab,
        memberId,
        isLoggedIn,
        authLoading,
        loading,
        preview,
        pending,
        endedConcert,
        retryCount
    ]);


    
    // 조회 재시도
    

    function retry() {

        setRetryCount(count => count + 1);

    }


    
    // View에 데이터 전달
    

    return {

        // 공연 및 예매 정보
        concert,
        tickets,

        // 공연 날짜
        dates,
        selectedDate,
        changeDate,

        // 공연 회차
        sessions: filteredSessions,
        selectedSession,
        selectedSessionId,
        changeSession,

        // 실제 DB 식별자 및 외부 식별자
        dbConcertId,
        dbSessionId,
        sessionKey,
        external,
        setlistId,

        // 세트리스트
        setlist: visibleSetlist,
        setlistLoading,
        setlistError,
        showAll,
        hasMore,
        toggleSetlist,

        // 공연 후기
        reviews,
        reviewLoading,
        reviewError,
        tab,
        setTab,
        reviewAvailable,
        endedConcert,

        // 외부 공연 등록 및 후기 작성
        importing,
        importError,
        writeReview,

        // 회원 정보
        isLoggedIn,
        authLoading,

        // 조회 상태
        preview,
        pending,
        loading,
        error,
        retry,

        canResolveSongs,
        openSetlistSong,
        resolvingSong,
        songResolveError

    };
}
