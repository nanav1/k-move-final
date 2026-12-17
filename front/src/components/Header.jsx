import { Link, useNavigate, useLocation } from "react-router-dom";
import { DropdownMenu, Select } from "radix-ui";
import { Search, CircleUserRound, UserRound, LogOut, ShieldCheck, ChevronDown, Check } from "lucide-react";

import { useAuth } from "../contexts/AuthContext";
import { useMusicSearchController } from "../controllers/music/useMusicSearchController";
import { useLogoutController } from "../controllers/auth/useLogoutController";

import NotificationDropdown from "./NotificationDropdown";

import "./Header.css";

// 공통 헤더
export default function Header() {

    const navigate = useNavigate();
    const location = useLocation();

    // 음악 검색
    const {
        type,
        setType,
        query,
        setQuery,
        handleSearch
    } = useMusicSearchController();

    // 회원 인증 정보
    const { user, isLoggedIn, loading } = useAuth();

    // 로그아웃
    const {
        logoutLoading,
        handleLogout
    } = useLogoutController();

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

                    {/* 로그인 회원 알림 */}
                    {!loading && isLoggedIn && (

                        <NotificationDropdown key={user.id} />

                    )}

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

                                    {user.role === "ADMIN" ? (

                                        <DropdownMenu.Item
                                            className="member-menu-item"
                                            onSelect={() => navigate("/admin")}
                                        >
                                            <ShieldCheck size={18} />
                                            관리자 페이지
                                        </DropdownMenu.Item>

                                    ) : (

                                        <DropdownMenu.Item
                                            className="member-menu-item"
                                            onSelect={() => navigate("/mypage")}
                                        >
                                            <UserRound size={18} />
                                            마이페이지
                                        </DropdownMenu.Item>

                                    )}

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
                        <Link
                            to="/login"
                            className="login-button"
                            state={{
                                from: ["/login", "/signup"].includes(location.pathname)
                                    ? location.state?.from
                                    : location
                            }}
                        >
                            <CircleUserRound size={22} />
                            로그인
                        </Link>
                    )}

                </div>

            </div>
        </header>
    );
}