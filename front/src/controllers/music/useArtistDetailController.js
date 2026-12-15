import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";

import {
    getApiArtistDetail
} from "../../models/music/musicDetailModel";

import {
    getApiArtistConcerts
} from "../../models/concert/concertModel";


// SCR-003 아티스트 상세 화면 Controller
export function useArtistDetailController() {

    // URL에서 아티스트 MBID 가져오기
    const { artistId } = useParams();

    // 아티스트 기본 정보
    const [artist, setArtist] = useState(null);

    // 최근 발매 앨범
    const [recentAlbums, setRecentAlbums] = useState([]);

    // 예정 및 지난 공연
    const [upcomingConcerts, setUpcomingConcerts] = useState([]);
    const [pastConcerts, setPastConcerts] = useState([]);

    // 아티스트 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 공연 조회 상태
    const [concertLoading, setConcertLoading] = useState(true);
    const [concertError, setConcertError] = useState("");

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);


    // ========================================
    // 아티스트 상세 정보 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadArtistDetail() {

            setLoading(true);
            setError("");
            setArtist(null);
            setRecentAlbums([]);

            try {

                const data = await getApiArtistDetail(artistId);

                if (active) {

                    setArtist(data.artist);

                    // 최근 발매 앨범 최대 3건
                    setRecentAlbums(data.albums.slice(0, 3));
                }

            } catch (err) {

                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "아티스트 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadArtistDetail();

        return () => {
            active = false;
        };

    }, [artistId, retryCount]);


    // ========================================
    // 예정 및 지난 공연 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadConcerts() {

            setConcertLoading(true);
            setConcertError("");
            setUpcomingConcerts([]);
            setPastConcerts([]);

            try {

                const [upcoming, past] = await Promise.all([
                    getApiArtistConcerts(artistId, "upcoming", 3),
                    getApiArtistConcerts(artistId, "past", 3)
                ]);

                if (active) {

                    setUpcomingConcerts(upcoming);
                    setPastConcerts(past);
                }

            } catch (err) {

                if (active) {
                    setConcertError(
                        err.response?.data?.message ||
                        err.message ||
                        "공연 정보 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setConcertLoading(false);
                }
            }
        }

        loadConcerts();

        return () => {
            active = false;
        };

    }, [artistId, retryCount]);


    // ========================================
    // 조회 재시도
    // ========================================

    function retry() {
        setRetryCount(count => count + 1);
    }


    // ========================================
    // View에 데이터 전달
    // ========================================

    return {
        artist,
        upcomingConcerts,
        pastConcerts,
        recentAlbums,
        concertLoading,
        concertError,
        loading,
        error,
        retry
    };
}