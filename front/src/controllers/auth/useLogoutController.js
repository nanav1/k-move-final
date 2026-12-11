import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

export function useLogoutController() {

    const navigate = useNavigate();

    const { logout } = useAuth();

    // 로그아웃 요청 상태
    const [logoutLoading, setLogoutLoading] = useState(false);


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


    // 외부에서 사용할 상태 및 함수
    return {
        logoutLoading,
        handleLogout
    };
}