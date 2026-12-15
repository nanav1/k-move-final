import { useState, useEffect } from "react";
import { useSearchParams } from "react-router-dom";
import { searchApiMusic } from "../../models/music/musicModel";

// SCR-002 음악 검색 결과 Controller
export function useSearchResultController() {

    // URL에서 검색 조건 받아오기
    const [searchParams] = useSearchParams();

    // 검색 대상 및 검색어
    const type = searchParams.get("type") ?? "artist";
    const query = searchParams.get("query") ?? "";

    // 검색 결과
    const [results, setResults] = useState([]);

    // 로딩 상태
    const [loading, setLoading] = useState(true);

    // 오류 상태
    const [error, setError] = useState("");

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);

    // 검색 조건 변경 시 API 호출
    useEffect(() => {

        let active = true;

        async function loadResults() {

            setLoading(true);
            setError("");
            setResults([]);

            try {

                // Model에서 실제 검색 결과 받아오기
                const data = await searchApiMusic(type, query);

                if (active) {
                    setResults(data);
                }

            } catch (err) {

                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "음악 검색에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadResults();

        return () => {
            active = false;
        };

    }, [type, query, retryCount]);

    // 검색 재시도
    function retry() {
        setRetryCount(count => count + 1);
    }

    // View에 데이터 전달
    return {
        type,
        query,
        results,
        loading,
        error,
        retry
    };
}