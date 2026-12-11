import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../contexts/AuthContext";
import Header from "../components/Header";
import Loading from "../components/Loading";
import ErrorMessage from "../components/ErrorMessage";

// 관리자 레이아웃
export default function AdminLayout() {

    const { user, isLoggedIn, loading, authError } = useAuth();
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
            <Header />

            <div>
                <aside>
                    관리자 메뉴
                </aside>

                <main className="main-content">
                    <Outlet />
                </main>
            </div>
        </>
    );
}