import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

export function useHeaderController() {

    const navigate = useNavigate();

    // 검색 대상
    const [type, setType] = useState("artist");

    // 검색어
    const [query, setQuery] = useState("");

    // 회원 인증 정보
    const { user, isLoggedIn, loading, logout } = useAuth();

    // 로그아웃 요청 상태
    const [logoutLoading, setLogoutLoading] = useState(false);


    // 검색
    function handleSearch(e) {

        e.preventDefault();

        if (!query.trim()) return;

        const params = new URLSearchParams({
            type: type,
            query: query.trim()
        });

        navigate(`/search?${params.toString()}`);
    }


    // 마이페이지 이동
    function handleMyPage() {

        navigate("/mypage");
    }


    // 로그아웃
    async function handleLogout() {

        if (logoutLoading) return;

        setLogoutLoading(true);

        try {

            const response = await logout();

            if (response.success) {
                navigate("/");
            } else {
                alert(response.message || "로그아웃에 실패했습니다.");
            }

        } catch (err) {

            alert(
                err.response?.data?.message ||
                "로그아웃에 실패했습니다."
            );

        } finally {
            setLogoutLoading(false);
        }
    }


    // View에서 사용할 상태 및 함수
    return {
        type,
        setType,
        query,
        setQuery,
        user,
        isLoggedIn,
        loading,
        logoutLoading,
        handleSearch,
        handleMyPage,
        handleLogout
    };
}