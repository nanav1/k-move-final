import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    getApiSongDetail,
    getApiSongReviews
} from "../../models/music/musicDetailModel";


// SCR-005 곡 상세 화면 Controller
export function useSongDetailController() {

    const { songId } = useParams();

    // 로그인 회원 정보
    const {
        user,
        isLoggedIn,
        loading: authLoading
    } = useAuth();

    const memberId = user?.id ?? null;

    // 곡 및 수록 앨범 정보
    const [song, setSong] = useState(null);
    const [albums, setAlbums] = useState([]);

    // 곡 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // 감상 조회 상태
    const [reviewResult, setReviewResult] = useState(null);

    // 재시도 상태
    const [retryCount, setRetryCount] = useState(0);

    // 감상 탭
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

    // 비회원은 공개 감상만 조회
    const scope = isLoggedIn ? tab : "others";


    // ========================================
    // 곡 상세 정보 조회
    // ========================================

    useEffect(() => {

        let active = true;

        async function loadSongDetail() {

            setLoading(true);
            setError("");
            setSong(null);
            setAlbums([]);

            try {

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


    // ========================================
    // 곡 감상 통합 조회
    // ========================================

    useEffect(() => {

        if (authLoading) return;

        let active = true;

        async function loadReviews() {

            setReviewResult(null);

            try {

                const data = await getApiSongReviews(
                    songId,
                    scope
                );

                if (active) {
                    setReviewResult({
                        songId,
                        memberId,
                        isLoggedIn,
                        scope,
                        retryCount,
                        items: data,
                        error: ""
                    });
                }

            } catch (err) {

                if (active) {
                    setReviewResult({
                        songId,
                        memberId,
                        isLoggedIn,
                        scope,
                        retryCount,
                        items: [],
                        error:
                            err.response?.data?.message ||
                            err.message ||
                            "곡 감상 조회에 실패했습니다."
                    });
                }
            }
        }

        loadReviews();

        return () => {
            active = false;
        };

    }, [
        songId,
        scope,
        memberId,
        isLoggedIn,
        authLoading,
        retryCount
    ]);


    // 현재 조회 조건과 일치하는 감상만 표시
    const validResult =
        !authLoading &&
        reviewResult !== null &&
        reviewResult.songId === songId &&
        reviewResult.memberId === memberId &&
        reviewResult.isLoggedIn === isLoggedIn &&
        reviewResult.scope === scope &&
        reviewResult.retryCount === retryCount;

    const reviews = validResult
        ? reviewResult.items
        : [];

    const reviewLoading = !validResult;

    const reviewError = validResult
        ? reviewResult.error
        : "";


    // 감상 탭 변경
    function changeTab(nextTab) {

        if (!isLoggedIn && nextTab === "mine") return;

        setTab(nextTab);
    }


    // 조회 재시도
    function retry() {
        setRetryCount(count => count + 1);
    }


    // View에 데이터 전달
    return {
        song,
        albums,
        reviews,
        tab: scope,
        setTab: changeTab,
        isLoggedIn,
        authLoading,
        reviewLoading,
        reviewError,
        loading,
        error,
        retry
    };
}