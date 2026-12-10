import { Link, useNavigate } from "react-router-dom";
import { Search, CircleUserRound, UserRound, LogOut } from "lucide-react";
import { useState } from "react";
import { useAuth } from "../contexts/AuthContext";
import { DropdownMenu, Select } from "radix-ui";
import { ChevronDown, Check } from "lucide-react";

import "./Header.css";

import "./Header.css";

// 공통헤더
export default function Header() {

    const navigate = useNavigate();

    // 검색대상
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
                    <Select.Root value={type} onValueChange={setType}>

                        <Select.Trigger
                            className="search-select-trigger"
                            aria-label="검색 대상"
                        >
                            <Select.Value />

                            <Select.Icon asChild>
                                <ChevronDown size={16} />
                            </Select.Icon>
                        </Select.Trigger>

                        <Select.Portal>
                            <Select.Content
                                className="search-select-content"
                                position="popper"
                                sideOffset={6}
                            >
                                <Select.Viewport>

                                    {[
                                        { value: "artist", label: "아티스트" },
                                        { value: "album", label: "앨범" },
                                        { value: "song", label: "곡" }
                                    ].map(item => (
                                        <Select.Item
                                            key={item.value}
                                            value={item.value}
                                            className="search-select-item"
                                        >
                                            <Select.ItemText>
                                                {item.label}
                                            </Select.ItemText>

                                            <Select.ItemIndicator>
                                                <Check size={14} />
                                            </Select.ItemIndicator>
                                        </Select.Item>
                                    ))}

                                </Select.Viewport>
                            </Select.Content>
                        </Select.Portal>

                    </Select.Root>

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
                <div className="header-member">

                    {loading ? (
                        <div className="header-member-loading" />

                    ) : isLoggedIn ? (

                        <DropdownMenu.Root>

                            {/* 프로필 버튼 */}
                            <DropdownMenu.Trigger asChild>
                                <button
                                    type="button"
                                    className="profile-button"
                                    aria-label="회원 메뉴"
                                >
                                    {user.profileImageUrl ? (
                                        <img
                                            src={user.profileImageUrl}
                                            alt="프로필 사진"
                                        />
                                    ) : (
                                        <CircleUserRound size={32} />
                                    )}
                                </button>
                            </DropdownMenu.Trigger>

                            {/* 회원 드롭다운 */}
                            <DropdownMenu.Portal>
                                <DropdownMenu.Content
                                    className="member-dropdown"
                                    align="end"
                                    sideOffset={12}
                                >

                                    <DropdownMenu.Label className="member-info">
                                        <strong>{user.nickname}</strong>
                                        <span>{user.email}</span>
                                    </DropdownMenu.Label>

                                    <DropdownMenu.Item
                                        className="member-menu-item"
                                        onSelect={() => navigate("/mypage")}
                                    >
                                        <UserRound size={18} />
                                        마이페이지
                                    </DropdownMenu.Item>

                                    <DropdownMenu.Item
                                        className="member-menu-item"
                                        onSelect={handleLogout}
                                        disabled={logoutLoading}
                                    >
                                        <LogOut size={18} />
                                        {logoutLoading ? "처리 중..." : "로그아웃"}
                                    </DropdownMenu.Item>

                                </DropdownMenu.Content>
                            </DropdownMenu.Portal>

                        </DropdownMenu.Root>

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