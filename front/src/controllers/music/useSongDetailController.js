import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    getApiSongDetail
} from "../../models/music/musicDetailModel";

// SCR-005 곡 상세 화면 Controller
export function useSongDetailController() {

    // URL에서 곡 MBID 가져오기
    const { songId } = useParams();

    // 로그인 회원 정보
    const {
        user,
        isLoggedIn,
        loading: authLoading
    } = useAuth();

    const memberId = user?.id ?? null;

    // 곡 기본 정보
    const [song, setSong] = useState(null);

    // 수록 앨범 목록
    const [albums, setAlbums] = useState([]);

    // 로딩 및 오류 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);

    // 감상 API 연동 전까지 빈 배열 사용
    const reviews = [];

    // 감상 탭 상태 관리
    const [tab, setTab] = useState(
        isLoggedIn ? "mine" : "others"
    );

    // 이전 로그인 상태
    const [prevAuth, setPrevAuth] = useState({
        isLoggedIn,
        memberId
    });

    // 로그인 상태 변경 시 기본 탭 초기화
    if (
        prevAuth.isLoggedIn !== isLoggedIn ||
        prevAuth.memberId !== memberId
    ) {
        setPrevAuth({ isLoggedIn, memberId });
        setTab(isLoggedIn ? "mine" : "others");
    }
    // 곡 상세 정보 조회
    useEffect(() => {

        let active = true;

        async function loadSongDetail() {

            setLoading(true);
            setError("");
            setSong(null);
            setAlbums([]);

            try {

                // 실제 백엔드 데이터 조회
                const data = await getApiSongDetail(songId);

                if (active) {

                    setSong(data.song);
                    setAlbums(data.albums);
                }

            } catch (err) {

                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "곡 조회에 실패했습니다."
                    );
                }

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadSongDetail();

        return () => {
            active = false;
        };

    }, [songId, retryCount]);

    // 조회 재시도
    function retry() {
        setRetryCount(count => count + 1);
    }

    // View에 데이터 전달
    return {
        song,
        albums,
        reviews,
        tab,
        setTab,
        isLoggedIn,
        authLoading,
        loading,
        error,
        retry
    };
}