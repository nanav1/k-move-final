import { Link, useLocation } from "react-router-dom";
import { Heart } from "lucide-react";
import { useAuth } from "../../contexts/AuthContext";
import "./MusicCard.css";

export default function FavoriteButton() {

    // 로그인 여부 확인
    const { isLoggedIn } = useAuth();

    // 현재 화면 위치
    const location = useLocation();

    // 비회원이면 로그인 화면으로 이동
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

    // 회원의 즐겨찾기 버튼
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