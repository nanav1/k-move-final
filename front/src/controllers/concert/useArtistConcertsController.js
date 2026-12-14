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

    const { artistId } = useParams();

    // 아티스트 및 공연 정보
    const [artist, setArtist] = useState(null);
    const [concerts, setConcerts] = useState([]);

    // 공연 유형 및 페이지
    const [type, setType] = useState("upcoming");
    const [page, setPage] = useState(1);
    const [hasMore, setHasMore] = useState(false);

    // 조회 상태
    const [artistLoading, setArtistLoading] = useState(true);
    const [artistError, setArtistError] = useState("");

    const [loading, setLoading] = useState(true);
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);


    // ========================================
    // 아티스트 기본 정보 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadArtist() {

            setArtistLoading(true);
            setArtistError("");
            setArtist(null);

            try {

                const data = await getApiArtistDetail(artistId);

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

        let active = true;

        async function loadConcerts() {

            setLoading(true);
            setError("");
            setPending(false);

            if (page === 1) {
                setConcerts([]);
            }

            try {

                const data = await getArtistConcerts(
                    artistId,
                    type,
                    page
                );

                if (active) {

                    setPending(data.pending);
                    setHasMore(data.hasMore);

                    setConcerts(previous => {

                        const results = page === 1
                            ? data.concerts
                            : [...previous, ...data.concerts];

                        // 중복 공연 제거
                        const uniqueConcerts = [];
                        const concertIds = new Set();

                        for (let i = 0; i < results.length; i++) {

                            const concert = results[i];

                            if (!concert.concertId ||
                                concertIds.has(concert.concertId)) {
                                continue;
                            }

                            concertIds.add(concert.concertId);
                            uniqueConcerts.push(concert);
                        }

                        return sortConcerts(uniqueConcerts, type);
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

    }, [artistId, type, page, retryCount]);


    // 공연 유형 변경
    function changeType(nextType) {

        if (nextType === type) return;

        setConcerts([]);
        setHasMore(false);
        setPage(1);
        setType(nextType);
    }


    // 더보기
    function loadMore() {

        if (!loading && hasMore && !error && !pending) {
            setPage(previous => previous + 1);
        }
    }


    // 재시도
    function retry() {
        setRetryCount(previous => previous + 1);
    }


    return {

        artist,
        artistLoading,
        artistError,

        concerts,
        type,
        changeType,

        hasMore,
        loadMore,

        loading,
        pending,
        error,
        retry
    };
}