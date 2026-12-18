import { useState, useEffect } from "react";

import {
    ARCHIVE_TYPES,
    DEFAULT_ARCHIVE_FILTER,
    getArchiveStatsData,
    getArchiveRecordsData,
} from "../../models/archive/archiveModel";


// SCR-011 마이페이지 기록 Controller
export function useArchiveController() {

    // 활동 통계
    const [stats, setStats] = useState(null);
    const [statsLoading, setStatsLoading] = useState(true);
    const [statsError, setStatsError] = useState("");
    const [statsRetryCount, setStatsRetryCount] = useState(0);


    // 개인 기록
    const [records, setRecords] = useState([]);
    const [totalCount, setTotalCount] = useState(0);
    const [recordsPartial, setRecordsPartial] = useState(false);

    const [recordsLoading, setRecordsLoading] = useState(true);
    const [recordsError, setRecordsError] = useState("");
    const [recordsRetryCount, setRecordsRetryCount] = useState(0);


    // 검색 조건
    const [filter, setFilter] = useState({
        ...DEFAULT_ARCHIVE_FILTER,
    });

    const [appliedFilter, setAppliedFilter] = useState({
        ...DEFAULT_ARCHIVE_FILTER,
    });


    // 개인 활동 통계 조회
    useEffect(() => {

        let active = true;

        async function loadStats() {

            setStatsLoading(true);
            setStatsError("");

            try {

                const result = await getArchiveStatsData();

                if (!active) return;

                setStats(result);

            } catch (err) {

                if (!active) return;

                setStatsError(
                    err.response?.data?.message ||
                    err.message ||
                    "활동 통계를 조회하지 못했습니다."
                );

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


    // 개인 기록 목록 조회
    useEffect(() => {

        let active = true;

        async function loadRecords() {

            setRecordsLoading(true);
            setRecordsError("");

            try {

                const result =
                    await getArchiveRecordsData(appliedFilter);

                if (!active) return;

                setRecords(result.items ?? []);
                setTotalCount(result.totalCount ?? 0);
                setRecordsPartial(result.partial === true);

            } catch (err) {

                if (!active) return;

                setRecords([]);
                setTotalCount(0);
                setRecordsPartial(false);

                setRecordsError(
                    err.response?.data?.message ||
                    err.message ||
                    "기록 목록을 조회하지 못했습니다."
                );

            } finally {

                if (active) {
                    setRecordsLoading(false);
                }
            }
        }

        loadRecords();

        return () => {
            active = false;
        };

    }, [
        appliedFilter,
        recordsRetryCount,
    ]);


    // 검색 조건 변경
    function updateFilter(name, value) {

        setFilter((previous) => {

            const next = {
                ...previous,
                [name]: value,
            };

            // 공연 이외의 유형에서는 관람일 조건 초기화
            if (
                name === "type" &&
                value !== ARCHIVE_TYPES.CONCERT
            ) {

                next.fromDate = "";
                next.toDate = "";

                if (next.sort.startsWith("ATTENDED_")) {
                    next.sort = "LATEST";
                }
            }

            return next;
        });
    }


    // 검색 조건 적용
    function applyFilter() {

        setAppliedFilter({
            ...filter,
        });
    }


    // 검색 조건 초기화
    function resetFilter() {

        setFilter({
            ...DEFAULT_ARCHIVE_FILTER,
        });

        setAppliedFilter({
            ...DEFAULT_ARCHIVE_FILTER,
        });
    }


    // 활동 통계 재조회
    function retryStats() {

        setStatsRetryCount(
            (previous) => previous + 1
        );
    }


    // 개인 기록 재조회
    function retryRecords() {

        setRecordsRetryCount(
            (previous) => previous + 1
        );
    }


    // View에 전달할 상태 및 처리 함수
    return {

        // 활동 통계
        stats,
        statsLoading,
        statsError,
        retryStats,

        // 개인 기록
        records,
        totalCount,
        recordsPartial,
        recordsLoading,
        recordsError,
        retryRecords,

        // 검색 조건
        filter,
        updateFilter,
        applyFilter,
        resetFilter,
    };
}