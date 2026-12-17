
import {
    Navigate,
    Outlet,
    useLocation,
    NavLink,
    Link
} from "react-router-dom";

import {
    LayoutDashboard,
    Users,
    FileText,
    CalendarDays,
    History,
    ArrowLeft
} from "lucide-react";

import { useAuth } from "../contexts/AuthContext";
import Header from "../components/Header";
import Loading from "../components/Loading";
import ErrorMessage from "../components/ErrorMessage";

import "./Layout.css";


// 관리자 메뉴 목록
const adminMenus = [
    {
        path: "/admin",
        label: "대시보드",
        icon: LayoutDashboard,
        end: true
    },
    {
        path: "/admin/users",
        label: "회원 관리",
        icon: Users
    },
    {
        path: "/admin/reviews",
        label: "게시글 관리",
        icon: FileText
    },
    {
        path: "/admin/concerts",
        label: "공연 관리",
        icon: CalendarDays
    },
    {
        path: "/admin/action-logs",
        label: "작업 이력",
        icon: History
    }
];


// 관리자 공통 레이아웃
export default function AdminLayout() {

    const {
        user,
        isLoggedIn,
        loading,
        authError
    } = useAuth();

    const location = useLocation();


    // 인증 확인 중
    if (loading) {
        return <Loading />;
    }


    // 인증 확인 실패
    if (authError && !isLoggedIn) {
        return <ErrorMessage message={authError} />;
    }


    // 비회원 접근 제한
    if (!isLoggedIn) {
        return (
            <Navigate
                to="/login"
                state={{ from: location }}
                replace
            />
        );
    }


    // 관리자 권한 확인
    if (user?.role !== "ADMIN") {
        return <Navigate to="/" replace />;
    }


    return (
        <>
            {/* 기존 공통 헤더 */}
            <Header />

            <div className="admin-layout">

                {/* 1. 관리자 사이드바 */}
                <aside className="admin-sidebar">

                    <div className="admin-sidebar-title">
                        관리자 메뉴
                    </div>

                    <nav
                        className="admin-nav"
                        aria-label="관리자 메뉴"
                    >
                        {adminMenus.map(menu => (

                            <NavLink
                                key={menu.path}
                                to={menu.path}
                                end={menu.end}
                                className={({ isActive }) =>
                                    `admin-nav-item ${
                                        isActive ? "active" : ""
                                    }`
                                }
                            >

                                <menu.icon size={20} />

                                <span>{menu.label}</span>

                            </NavLink>

                        ))}
                    </nav>


                    {/* 일반 사용자 화면 이동 */}
                    <Link
                        to="/"
                        className="admin-home-link"
                    >
                        <ArrowLeft size={18} />

                        서비스 홈

                    </Link>

                </aside>


                {/* 2. 관리자 화면별 본문 */}
                <main className="admin-content">

                    <Outlet />

                </main>

            </div>
        </>
    );
}
