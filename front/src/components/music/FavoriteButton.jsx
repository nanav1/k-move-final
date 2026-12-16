import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { Heart } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";

import {
    toggleArtistFavorite
} from "../../models/music/musicModel";

import "./MusicCard.css";


// 회원 즐겨찾기 버튼
function MemberFavoriteButton({
    artistId,
    isFavorite
}) {

    const [favorite, setFavorite] = useState(isFavorite);
    const [processing, setProcessing] = useState(false);
    const [error, setError] = useState("");


    // 즐겨찾기 등록 및 해제
    async function handleFavorite() {

        if (processing || !artistId) return;

        setProcessing(true);
        setError("");

        try {

            const nextFavorite = await toggleArtistFavorite(
                artistId,
                favorite
            );

            setFavorite(nextFavorite);

        } catch (err) {

            setError(
                err.response?.data?.message ||
                err.message ||
                "즐겨찾기 변경에 실패했습니다."
            );

        } finally {

            setProcessing(false);
        }
    }


    return (
        <>
            <button
                type="button"
                className="music-favorite-button"
                aria-label={
                    favorite ? "즐겨찾기 해제" : "즐겨찾기 등록"
                }
                aria-pressed={favorite}
                onClick={handleFavorite}
                disabled={
                    processing ||
                    !artistId ||
                    typeof isFavorite !== "boolean"
                }
            >
                <Heart
                    fill={favorite ? "currentColor" : "none"}
                />
            </button>

            {error && (
                <span role="alert">{error}</span>
            )}
        </>
    );
}


// 즐겨찾기 공통 컴포넌트
export default function FavoriteButton({
    artistId,
    isFavorite
}) {

    const {
        user,
        isLoggedIn,
        loading
    } = useAuth();

    const location = useLocation();


    // 인증 확인 중
    if (loading) {
        return (
            <button
                type="button"
                className="music-favorite-button"
                aria-label="즐겨찾기"
                disabled
            >
                <Heart />
            </button>
        );
    }


    // 비회원은 로그인 화면으로 이동
    if (!isLoggedIn) {
        return (
            <Link
                to="/login"
                state={{ from: location }}
                className="music-favorite-button"
                aria-label="로그인 후 즐겨찾기"
            >
                <Heart />
            </Link>
        );
    }


    // 회원 즐겨찾기 버튼
    return (
        <MemberFavoriteButton
            key={`${user?.id}:${artistId}:${isFavorite}`}
            artistId={artistId}
            isFavorite={isFavorite}
        />
    );
}