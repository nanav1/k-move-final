import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    getMockAlbum,
    getMockAlbumTracks
} from "../../models/music/musicDetailModel";

import {
    getMockAlbumReviews
} from "../../models/music/musicReviewModel";

// SCR-004 앨범 상세 화면 Controller
export function useAlbumDetailController() {

    // URL에서 앨범 ID 가져오기
    const { albumId } = useParams();

    // 로그인 회원 정보
    const { user, isLoggedIn, loading } = useAuth();

    const memberId = user?.id ?? null;

    // 감상 탭 상태 관리
    const [tab, setTab] = useState(
        isLoggedIn ? "mine" : "others"
    );

    // 로그인 회원 변경 시 기본 탭 설정
    useEffect(() => {
        setTab(isLoggedIn ? "mine" : "others");
    }, [isLoggedIn, memberId]);

    // 앨범 기본 정보 조회
    const album = getMockAlbum(albumId);

    // 앨범 수록곡 조회
    const tracks = getMockAlbumTracks(albumId);

    // 감상 목록 조회
    const reviews = loading
        ? []
        : getMockAlbumReviews(albumId, memberId, tab);

    // View에 데이터 전달
    return {
        album,
        tracks,
        reviews,
        tab,
        setTab,
        isLoggedIn,
        loading
    };
}