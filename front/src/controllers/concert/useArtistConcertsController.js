
import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";

import {
    getApiArtistDetail
} from "../../models/music/musicDetailModel";

import {
    getArtistConcerts,
    sortConcerts
} from "../../models/concert/concertModel";


// SCR-024 아티스트별 공연 목록 Controller
export function useArtistConcertsController() {

    // URL에서 아티스트 MBID 가져오기
    const { artistId } = useParams();


    // ========================================
    // 아티스트 및 공연 정보
    // ========================================

    const [artist, setArtist] = useState(null);
    const [concerts, setConcerts] = useState([]);


    // ========================================
    // 공연 유형 및 페이지 관리
    // ========================================

    const [type, setType] = useState("upcoming");
    const [page, setPage] = useState(1);
    const [hasMore, setHasMore] = useState(false);

    const [previousArtistId, setPreviousArtistId] =
        useState(artistId);


    // ========================================
    // 조회 상태
    // ========================================

    const [artistLoading, setArtistLoading] = useState(true);
    const [artistError, setArtistError] = useState("");

    const [loading, setLoading] = useState(true);
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");

    const [retryCount, setRetryCount] = useState(0);


    // ========================================
    // 아티스트 변경 시 조회 상태 초기화
    // ========================================

    if (previousArtistId !== artistId) {

        setPreviousArtistId(artistId);

        setArtist(null);
        setConcerts([]);

        setType("upcoming");
        setPage(1);
        setHasMore(false);

        setLoading(true);
        setArtistLoading(true);

        setError("");
        setArtistError("");
        setPending(false);

    }


    // ========================================
    // 아티스트 기본 정보 조회
    // ========================================

    useEffect(() => {

        if (!artistId) return;

        let active = true;

        async function loadArtist() {

            setArtistLoading(true);
            setArtistError("");
            setArtist(null);

            try {

                const data = await getApiArtistDetail(
                    artistId
                );

                if (active) {
                    setArtist(data.artist);
                }

            } catch (err) {

                if (active) {

                    setArtistError(
                        err.response?.data?.message ||
                        err.message ||
                        "아티스트 조회에 실패했습니다."
                    );

                }

            } finally {

                if (active) {
                    setArtistLoading(false);
                }

            }
        }

        loadArtist();

        return () => {
            active = false;
        };

    }, [artistId, retryCount]);


    // ========================================
    // 아티스트별 공연 목록 조회
    // ========================================

    useEffect(() => {

        if (!artistId) return;

        let active = true;

        async function loadConcerts() {

            setLoading(true);
            setError("");
            setPending(false);

            // 첫 페이지 조회 시 기존 목록 초기화
            if (page === 1) {
                setConcerts([]);
                setHasMore(false);
            }

            try {

                // 예정 또는 지난 공연 조회
                const data = await getArtistConcerts(
                    artistId,
                    type,
                    page
                );

                if (active) {

                    setPending(data.pending);
                    setHasMore(data.hasMore);

                    setConcerts(previous => {

                        // 첫 페이지 또는 더보기 데이터 결합
                        const results = page === 1
                            ? data.concerts
                            : [
                                ...previous,
                                ...data.concerts
                            ];


                        // ========================================
                        // 중복 공연 제거
                        // ========================================

                        const uniqueConcerts = [];
                        const concertKeys = new Set();

                        for (
                            let i = 0;
                            i < results.length;
                            i++
                        ) {

                            const concert = results[i];


                            // API 공연 식별자 사용
                            const concertKey =
                                concert.concertKey ??
                                (
                                    concert.setlistId
                                        ? `setlist:${concert.setlistId}`
                                        : concert.concertId != null
                                            ? `db:${concert.concertId}`
                                            : null
                                );


                            // 식별자가 없거나 중복된 공연 제외
                            if (
                                !concertKey ||
                                concertKeys.has(concertKey)
                            ) {
                                continue;
                            }


                            concertKeys.add(concertKey);

                            uniqueConcerts.push({
                                ...concert,
                                concertKey
                            });

                        }


                        // 예정 및 지난 공연 날짜순 정렬
                        return sortConcerts(
                            uniqueConcerts,
                            type
                        );

                    });

                }

            } catch (err) {

                if (active) {

                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "공연 목록 조회에 실패했습니다."
                    );

                }

            } finally {

                if (active) {
                    setLoading(false);
                }

            }
        }

        loadConcerts();

        return () => {
            active = false;
        };

    }, [
        artistId,
        type,
        page,
        retryCount
    ]);


    // ========================================
    // 공연 유형 변경
    // ========================================

    function changeType(nextType) {

        if (
            nextType !== "upcoming" &&
            nextType !== "past"
        ) {
            return;
        }

        if (nextType === type) return;

        // 기존 공연 목록 초기화
        setConcerts([]);
        setHasMore(false);

        setError("");
        setPending(false);
        setLoading(true);

        // 첫 페이지부터 다시 조회
        setPage(1);
        setType(nextType);

    }


    // ========================================
    // 공연 목록 더보기
    // ========================================

    function loadMore() {

        if (
            loading ||
            !hasMore ||
            error ||
            pending
        ) {
            return;
        }

        setLoading(true);

        setPage(previous => previous + 1);

    }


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

        // 아티스트 정보
        artist,
        artistLoading,
        artistError,

        // 공연 목록
        concerts,

        // 공연 유형
        type,
        changeType,

        // 페이지 및 더보기
        hasMore,
        loadMore,

        // 조회 상태
        loading,
        pending,
        error,

        // 조회 재시도
        retry

    };
}
