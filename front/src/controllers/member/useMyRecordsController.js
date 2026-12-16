import { useState, useEffect } from "react";

import {
    getApiArchiveRecords
} from "../../models/member/archiveModel";


// SCR-011 나의 기록 Controller
export function useMyRecordsController() {

    // 기록 목록
    const [records, setRecords] = useState([]);
    const [totalCount, setTotalCount] = useState(0);
    const [partial, setPartial] = useState(false);

    // 기록 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 검색 조건
    const [type, setType] = useState("ALL");
    const [keyword, setKeyword] = useState("");
    const [searchKeyword, setSearchKeyword] = useState("");
    const [visibility, setVisibility] = useState("ALL");
    const [sort, setSort] = useState("LATEST");

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);



    // 나의 기록 목록 조회
    useEffect(() => {

        let active = true;

        async function loadRecords() {

            setLoading(true);
            setError("");

            try {

                const params = {
                    type,
                    sort
                };

                // 검색어
                if (searchKeyword) {
                    params.keyword = searchKeyword;
                }

                // 공개 여부
                if (visibility !== "ALL") {
                    params.isPublic = visibility === "PUBLIC";
                }

                const data = await getApiArchiveRecords(params);

                if (active) {

                    setRecords(data.items);
                    setTotalCount(data.totalCount);
                    setPartial(data.partial);
                }

            } catch (err) {

                if (active) {

                    setRecords([]);
                    setTotalCount(0);
                    setPartial(false);

                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "나의 기록 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadRecords();

        return () => {
            active = false;
        };

    }, [
        type,
        searchKeyword,
        visibility,
        sort,
        retryCount
    ]);


    // 기록 유형 변경
    function changeType(nextType) {

        setType(nextType);

        // 관람일 정렬은 공연 후기에서만 사용 가능
        if (
            nextType !== "CONCERT" &&
            sort.startsWith("ATTENDED_")
        ) {
            setSort("LATEST");
        }
    }


    // 검색 실행
    function handleSearch(event) {

        event.preventDefault();

        setSearchKeyword(keyword.trim());
    }


    // 검색 조건 초기화
    function resetFilters() {

        setType("ALL");
        setKeyword("");
        setSearchKeyword("");
        setVisibility("ALL");
        setSort("LATEST");
    }


    // 기록 조회 재시도
    function retry() {

        setRetryCount(count => count + 1);
    }


    // View에 전달할 상태 및 함수
    return {

        // 기록 목록
        records,
        totalCount,
        partial,

        // 기록 조회 상태
        loading,
        error,
        retry,

        // 검색 조건
        type,
        changeType,
        keyword,
        setKeyword,
        visibility,
        setVisibility,
        sort,
        setSort,

        // 검색 처리
        handleSearch,
        resetFilters
    };
}