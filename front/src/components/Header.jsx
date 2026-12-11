import { Link, useNavigate } from "react-router-dom";
import { Search, CircleUserRound } from "lucide-react";
import { useState } from "react";

import { useAuth } from "../contexts/auth";
import "./Header.css";

// 공통헤더
export default function Header() {

    const navigate = useNavigate();

    const [type, setType] = useState("artist"); // 검색대상
    const [query, setQuery] = useState("");     // 검색어

    const { user, logout } = useAuth();
    const [logoutError, setLogoutError] = useState("");
    const [loggingOut, setLoggingOut] = useState(false);

    async function handleLogout() {
        setLoggingOut(true);
        setLogoutError("");
        try {
            await logout();
            navigate("/");
        } catch (err) {
            setLogoutError(err.response?.data?.message || "로그아웃에 실패했습니다.");
        } finally {
            setLoggingOut(false);
        }
    }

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

    return (
        <header className="site-header">

            {/* 서비스 로고 */}
            <Link to="/" className="site-logo">
                J-POP ARCHIVE
            </Link>

            <div className="header-actions">

                {/* 검색 */}
                <form
                    className="header-search"
                    onSubmit={handleSearch}
                >
                    <select
                        aria-label="검색 대상"
                        value={type}
                        onChange={e => setType(e.target.value)}
                    >
                        <option value="artist">아티스트</option>
                        <option value="album">앨범</option>
                        <option value="song">곡</option>
                    </select>

                    <div className="search-input">
                        <input
                            type="search"
                            aria-label="검색어"
                            placeholder="검색어 입력"
                            value={query}
                            onChange={e => setQuery(e.target.value)}
                        />

                        <button type="submit" aria-label="검색">
                            <Search size={18} />
                        </button>
                    </div>
                </form>

                {/* 회원 메뉴 */}
                <div className="header-member-menu">
                    {user ? (
                        <>
                            <Link to="/mypage" className="login-button">{user.nickname}</Link>
                            <button type="button" className="login-button" onClick={handleLogout} disabled={loggingOut}>
                                로그아웃
                            </button>
                            {logoutError && <span role="alert">{logoutError}</span>}
                        </>
                    ) : (
                        <Link to="/login" className="login-button">
                            <CircleUserRound size={22} />
                            로그인
                        </Link>
                    )}
                </div>

            </div>
        </header>
    );
}