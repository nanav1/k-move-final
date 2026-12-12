import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../contexts/AuthContext";
import Loading from "../components/Loading";
import ErrorMessage from "../components/ErrorMessage";

// 회원 전용 페이지 접근 제한
export default function ProtectedRoute() {

    const { isLoggedIn, loading, authError } = useAuth();
    const location = useLocation();

    // 인증 확인 중
    if (loading) {
        return <Loading />;
    }

    // 인증 확인 실패
    if (authError && !isLoggedIn) {
        return <ErrorMessage message={authError} />;
    }

    // 비회원 접근
    if (!isLoggedIn) {
        return (
            <Navigate
                to="/login"
                state={{ from: location }}
                replace
            />
        );
    }

    // 회원 접근
    return <Outlet />;
}