import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";

import {
    getApiArtistDetail
} from "../../models/music/musicDetailModel";

// 한 번에 표시할 앨범 수
const PAGE_SIZE = 12;

// SCR-025 아티스트별 앨범 목록 Controller
export function useArtistAlbumsController() {

    const { artistId } = useParams();

    // 아티스트 및 앨범 정보
    const [artist, setArtist] = useState(null);
    const [albums, setAlbums] = useState([]);

    // 앨범 유형 및 표시 개수
    const [type, setType] = useState("all");
    const [visibleCount, setVisibleCount] = useState(PAGE_SIZE);

    // 로딩 및 오류 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);

    // 아티스트별 앨범 목록 조회
    useEffect(() => {

        let active = true;

        async function loadArtistAlbums() {

            setLoading(true);
            setError("");
            setArtist(null);
            setAlbums([]);
            setType("all");
            setVisibleCount(PAGE_SIZE);

            try {

                const data = await getApiArtistDetail(artistId);

                // 중복 앨범 제거
                const uniqueAlbums = [];
                const albumIds = new Set();

                for (let i = 0; i < data.albums.length; i++) {

                    const album = data.albums[i];

                    if (!album.albumId ||
                        albumIds.has(album.albumId)) {
                        continue;
                    }

                    albumIds.add(album.albumId);
                    uniqueAlbums.push(album);
                }

                // 최초 발매일 내림차순 정렬
                uniqueAlbums.sort((a, b) =>
                    (b.releaseDate ?? "")
                        .localeCompare(a.releaseDate ?? "")
                );

                if (active) {
                    setArtist(data.artist);
                    setAlbums(uniqueAlbums);
                }

            } catch (err) {

                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "앨범 목록 조회에 실패했습니다."
                    );  
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadArtistAlbums();

        return () => {
            active = false;
        };

    }, [artistId, retryCount]);

    // 앨범 유형 변경
    function changeType(nextType) {
        setType(nextType);
        setVisibleCount(PAGE_SIZE);
    }

    // 유형별 필터링
    const filteredAlbums = type === "all"
        ? albums
        : albums.filter(album => album.type === type);

    // 현재 표시할 앨범
    const visibleAlbums = filteredAlbums.slice(0, visibleCount);

    // 추가 앨범 존재 여부
    const hasMore = visibleCount < filteredAlbums.length;

    // 더보기
    function loadMore() {
        setVisibleCount(count => count + PAGE_SIZE);
    }

    // 재시도
    function retry() {
        setRetryCount(count => count + 1);
    }

    return {
        artist,
        albums: visibleAlbums,
        type,
        changeType,
        hasMore,
        loadMore,
        loading,
        error,
        retry
    };
}