import { useState, useEffect } from "react";

import {
    getApiArchiveStats,
    getApiArchiveUpcoming
} from "../../models/member/archiveModel";


// SCR-011 마이페이지 대시보드 Controller
export function useArchiveController() {

    // 개인 활동 통계
    const [stats, setStats] = useState(null);
    const [statsLoading, setStatsLoading] = useState(true);
    const [statsError, setStatsError] = useState("");

    // 다가오는 일정
    const [upcoming, setUpcoming] = useState(null);
    const [upcomingLoading, setUpcomingLoading] = useState(true);
    const [upcomingError, setUpcomingError] = useState("");

    // 조회 재시도
    const [statsRetryCount, setStatsRetryCount] = useState(0);
    const [upcomingRetryCount, setUpcomingRetryCount] = useState(0);


    // 개인 활동 통계 조회
    useEffect(() => {

        let active = true;

        async function loadStats() {

            setStatsLoading(true);
            setStatsError("");

            try {

                const data = await getApiArchiveStats();

                if (active) {
                    setStats(data);
                }

            } catch (err) {

                if (active) {
                    setStatsError(
                        err.response?.data?.message ||
                        err.message ||
                        "활동 통계 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setStatsLoading(false);
                }
            }
        }

        loadStats();

        return () => {
            active = false;
        };

    }, [statsRetryCount]);


    // 다가오는 공연 및 예매 조회
    useEffect(() => {

        let active = true;

        async function loadUpcoming() {

            setUpcomingLoading(true);
            setUpcomingError("");

            try {

                const data = await getApiArchiveUpcoming();

                if (active) {
                    setUpcoming(data);
                }

            } catch (err) {

                if (active) {
                    setUpcomingError(
                        err.response?.data?.message ||
                        err.message ||
                        "예정 일정 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setUpcomingLoading(false);
                }
            }
        }

        loadUpcoming();

        return () => {
            active = false;
        };

    }, [upcomingRetryCount]);


    // 통계 조회 재시도
    function retryStats() {

        setStatsRetryCount(count => count + 1);
    }


    // 예정 일정 조회 재시도
    function retryUpcoming() {

        setUpcomingRetryCount(count => count + 1);
    }


    // View에 전달
    return {
        stats,
        statsLoading,
        statsError,
        retryStats,

        upcoming,
        upcomingLoading,
        upcomingError,
        retryUpcoming
    };
}