
import { useState, useEffect, useCallback } from "react";
import { useAuth } from "../../contexts/AuthContext";

import {
    getCalendarEvents,
    getHomeSummary,
    sortUpcomingSchedules,
    getRecentReviews,
    filterCalendarEvents
} from "../../models/home/homeModel";


// SCR-001 메인 화면 Controller
export function useHomeController() {

    // 회원 인증 정보
    const {
        user,
        isLoggedIn,
        loading: authLoading
    } = useAuth();

    const memberId = user?.id ?? null;


    // ========================================
    // 캘린더 상태
    // ========================================

    const [events, setEvents] = useState([]);

    // 캘린더 조회 기간
    const [dateRange, setDateRange] = useState(null);

    // 선택한 날짜
    const [selectedDate, setSelectedDate] = useState("");

    // 검색어 및 즐겨찾기 필터
    const [keyword, setKeyword] = useState("");
    const [favoriteOnly, setFavoriteOnly] = useState(false);

    // 캘린더 조회 상태
    const [calendarLoading, setCalendarLoading] = useState(true);
    const [calendarPending, setCalendarPending] = useState(false);
    const [calendarError, setCalendarError] = useState("");


    // ========================================
    // 메인 화면 목록 상태
    // ========================================

    const [tickets, setTickets] = useState([]);
    const [concerts, setConcerts] = useState([]);
    const [reviews, setReviews] = useState([]);

    // 목록 조회 상태
    const [summaryLoading, setSummaryLoading] = useState(true);
    const [summaryPending, setSummaryPending] = useState(false);
    const [summaryError, setSummaryError] = useState("");

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);


    // ========================================
    // 캘린더 조회 기간 변경
    // ========================================

    const changeDateRange = useCallback((startDate, endDate) => {

        setDateRange(previous => {

            if (
                previous?.startDate === startDate &&
                previous?.endDate === endDate
            ) {
                return previous;
            }

            return {
                startDate,
                endDate
            };
        });

        setSelectedDate("");

    }, []);


    // ========================================
    // 캘린더 일정 조회
    // ========================================

    useEffect(() => {

        if (authLoading || !dateRange) return;

        let active = true;

        async function loadCalendar() {

            setCalendarLoading(true);
            setCalendarError("");
            setCalendarPending(false);
            setEvents([]);

            try {

                // 회원 식별은 서버 세션에서 처리
                const data = await getCalendarEvents(
                    dateRange.startDate,
                    dateRange.endDate
                );

                if (active) {

                    setEvents(data.events);
                    setCalendarPending(data.pending);

                }

            } catch (err) {

                if (active) {

                    setCalendarError(
                        err.response?.data?.message ||
                        err.message ||
                        "일정 정보를 불러올 수 없습니다."
                    );

                }

            } finally {

                if (active) {
                    setCalendarLoading(false);
                }

            }
        }

        loadCalendar();

        return () => {
            active = false;
        };

    }, [
        dateRange,
        memberId,
        isLoggedIn,
        authLoading,
        retryCount
    ]);


    // ========================================
    // 메인 화면 요약 정보 조회
    // ========================================

    useEffect(() => {

        if (authLoading) return;

        let active = true;

        async function loadSummary() {

            setSummaryLoading(true);
            setSummaryError("");
            setSummaryPending(false);

            setTickets([]);
            setConcerts([]);
            setReviews([]);

            try {

                // 회원 식별은 서버 세션에서 처리
                const data = await getHomeSummary();

                if (active) {

                    setTickets(data.tickets);
                    setConcerts(data.concerts);

                    // 회원 자신의 최근 후기
                    setReviews(
                        isLoggedIn ? data.reviews : []
                    );

                    setSummaryPending(data.pending);

                }

            } catch (err) {

                if (active) {

                    setSummaryError(
                        err.response?.data?.message ||
                        err.message ||
                        "일정 및 후기 정보를 불러올 수 없습니다."
                    );

                }

            } finally {

                if (active) {
                    setSummaryLoading(false);
                }

            }
        }

        loadSummary();

        return () => {
            active = false;
        };

    }, [
        memberId,
        isLoggedIn,
        authLoading,
        retryCount
    ]);


    // ========================================
    // 로그아웃 시 즐겨찾기 필터 초기화
    // ========================================

    useEffect(() => {

        if (!isLoggedIn) {
            setFavoriteOnly(false);
        }

    }, [isLoggedIn]);


    // ========================================
    // 캘린더 검색 및 필터링
    // ========================================

    const visibleEvents = filterCalendarEvents(
        events,
        keyword,
        favoriteOnly,
        isLoggedIn
    );


    // 선택한 날짜의 일정 목록
    const selectedEvents = visibleEvents.filter(event =>

        selectedDate &&
        event.start?.slice(0, 10) === selectedDate

    );


    // 날짜 선택
    function changeSelectedDate(date) {

        setSelectedDate(date);

    }


    // ========================================
    // 다가오는 예매 및 공연
    // ========================================

    // 다가오는 예매 최대 5건
    const upcomingTickets = sortUpcomingSchedules(
        tickets,
        "startDate",
        isLoggedIn
    );


    // 다가오는 공연 최대 5건
    const upcomingConcerts = sortUpcomingSchedules(
        concerts,
        "concertDate",
        isLoggedIn
    );


    // ========================================
    // 나의 최근 공연 후기
    // ========================================

    // 최근 공연 후기 최대 3건
    const recentReviews = getRecentReviews(
        reviews,
        isLoggedIn
    );


    // ========================================
    // 조회 재시도
    // ========================================

    function retry() {

        setRetryCount(previous => previous + 1);

    }


    // ========================================
    // View에 데이터 전달
    // ========================================

    return {

        // 회원 정보
        isLoggedIn,
        authLoading,

        // 캘린더
        events: visibleEvents,
        dateRange,
        changeDateRange,

        selectedDate,
        selectedEvents,
        changeSelectedDate,

        keyword,
        setKeyword,

        favoriteOnly,
        setFavoriteOnly,

        calendarLoading,
        calendarPending,
        calendarError,

        // 메인 화면 목록
        upcomingTickets,
        upcomingConcerts,
        recentReviews,

        summaryLoading,
        summaryPending,
        summaryError,

        // 조회 재시도
        retry

    };
}
