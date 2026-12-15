import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";

import {
    getApiArtistAlbums
} from "../../models/music/musicDetailModel";

// 한 번에 조회할 앨범 수
const PAGE_SIZE = 20;

// SCR-025 아티스트별 앨범 목록 Controller
export function useArtistAlbumsController() {

    const { artistId } = useParams();

    // 아티스트 및 앨범 정보
    const [artist, setArtist] = useState(null);
    const [albums, setAlbums] = useState([]);

    // 앨범 유형 및 페이지네이션
    const [type, setType] = useState("all");
    const [offset, setOffset] = useState(0);
    const [hasMore, setHasMore] = useState(false);

    // 로딩 및 오류 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);

    // 아티스트 변경 시 조회 조건 초기화
    const [prevArtistId, setPrevArtistId] = useState(artistId);

    if (prevArtistId !== artistId) {
        setPrevArtistId(artistId);
        setArtist(null);
        setAlbums([]);
        setType("all");
        setOffset(0);
        setHasMore(false);
        setLoading(true);
        setError("");
    }

    // 아티스트별 앨범 목록 조회
    useEffect(() => {

        let active = true;

        async function loadArtistAlbums() {

            setLoading(true);
            setError("");

            try {

                const data = await getApiArtistAlbums(
                    artistId,
                    type,
                    offset,
                    PAGE_SIZE
                );

                if (active) {

                    setArtist(data.artist);

                    // 최초 조회 또는 추가 조회
                    setAlbums(previous =>
                        offset === 0
                            ? data.albums
                            : [
                                ...previous.slice(0, offset),
                                ...data.albums
                            ]
                    );

                    setHasMore(data.hasMore);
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

    }, [artistId, type, offset, retryCount]);

    // 앨범 유형 변경
    function changeType(nextType) {

        if (type === nextType) return;

        setType(nextType);
        setOffset(0);
        setAlbums([]);
        setHasMore(false);
        setError("");
        setLoading(true);
    }

    // 더보기
    function loadMore() {

        if (loading || error || !hasMore) return;

        setLoading(true);
        setOffset(albums.length);
    }

    // 조회 재시도
    function retry() {
        setRetryCount(count => count + 1);
    }

    return {
        artist,
        albums,
        type,
        changeType,
        hasMore,
        loadMore,
        loading,
        error,
        retry
    };
}