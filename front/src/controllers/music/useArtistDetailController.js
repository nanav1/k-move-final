import { useCallback } from "react";
import { useParams } from "react-router-dom";

import { useSectionQuery } from "../../hooks/useSectionQuery";

import {
    getApiArtistInfo,
    getApiArtistRecentAlbums
} from "../../models/music/musicDetailModel";

import {
    getApiArtistConcerts
} from "../../models/concert/concertModel";

// SCR-003 아티스트 상세 화면 Controller
export function useArtistDetailController() {

    const { artistId } = useParams();

    // 아티스트 기본 정보 조회
    const fetchArtist = useCallback(
        () => getApiArtistInfo(artistId),
        [artistId]
    );

    // 최근 발매 앨범 조회
    const fetchAlbums = useCallback(
        () => getApiArtistRecentAlbums(artistId),
        [artistId]
    );

    // 다가오는 공연 조회
    const fetchUpcoming = useCallback(
        () => getApiArtistConcerts(
            artistId, "upcoming", 3
        ),
        [artistId]
    );

    // 지난 내한 공연 조회
    const fetchPast = useCallback(
        () => getApiArtistConcerts(
            artistId, "past", 3, "KR"
        ),
        [artistId]
    );

    // 섹션별 독립 조회
    const artist = useSectionQuery(
        fetchArtist, artistId
    );

    const albums = useSectionQuery(
        fetchAlbums, artistId
    );

    const upcoming = useSectionQuery(
        fetchUpcoming, artistId
    );

    const past = useSectionQuery(
        fetchPast, artistId
    );

    // View에 섹션별 데이터 및 상태 전달
    return {

        artist: artist.data,
        artistLoading: artist.loading,
        artistError: artist.error,
        retryArtist: artist.retry,

        recentAlbums: albums.data ?? [],
        albumLoading: albums.loading,
        albumError: albums.error,
        retryAlbums: albums.retry,

        upcomingConcerts: upcoming.data ?? [],
        upcomingLoading: upcoming.loading,
        upcomingError: upcoming.error,
        retryUpcoming: upcoming.retry,

        pastConcerts: past.data ?? [],
        pastLoading: past.loading,
        pastError: past.error,
        retryPast: past.retry
    };
}