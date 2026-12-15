import { useEffect, useState } from "react";

// 섹션별 독립 데이터 조회 및 재시도
export function useSectionQuery(
    query,
    queryKey,
    enabled = true
) {

    const [retryCount, setRetryCount] = useState(0);
    const [result, setResult] = useState(null);

    useEffect(() => {

        if (!enabled) return;

        let active = true;

        async function load() {

            try {

                const data = await query();

                if (active) {
                    setResult({
                        queryKey,
                        retryCount,
                        data,
                        error: ""
                    });
                }

            } catch (err) {

                if (active) {
                    setResult({
                        queryKey,
                        retryCount,
                        data: null,
                        error:
                            err.response?.data?.message ||
                            err.message ||
                            "정보를 불러올 수 없습니다."
                    });
                }
            }
        }

        load();

        // 이전 조회 결과가 현재 화면에 반영되는 것을 방지
        return () => {
            active = false;
        };

    }, [query, queryKey, enabled, retryCount]);

    // 현재 조회 조건과 일치하는 결과만 사용
    const valid =
        enabled &&
        result !== null &&
        result.queryKey === queryKey &&
        result.retryCount === retryCount;

    // 해당 섹션만 재조회
    function retry() {
        setRetryCount(count => count + 1);
    }

    return {
        data: valid ? result.data : null,
        loading: enabled && !valid,
        error: valid ? result.error : "",
        retry
    };
}