import { createContext, useContext, useState, useEffect } from "react";
import * as memberApi from "../api/memberApi";

// 회원 인증 Context
const AuthContext = createContext(null);

// 회원 인증 Provider
export function AuthProvider({
    children
    // ----------------------------------------------------------------
    ,restoreSession = memberApi.getMe // 개발 모드 (개발 종료 후 제거)
    , logoutSession = memberApi.logout
    //-----------------------------------------------------------------
}) {
    // 로그인 회원 정보
    const [user, setUser] = useState(null);

    // 초기 인증 확인 상태
    const [loading, setLoading] = useState(true);

    // 인증 확인 오류
    const [authError, setAuthError] = useState("");

    // 로그인 여부
    const isLoggedIn = user !== null;


    // 최초 접속 시 로그인 상태 확인
    useEffect(() => {
        let active = true;

        setLoading(true);
        setAuthError("");

        async function checkAuth() {
            try {
                // const response = await memberApi.getMe();
                // 개발 모드 (개발 종료 후 바로 위의 기존 코드로 복원)
                const response = await restoreSession();
                //------------------------------------------------

                if (!active) return;

                if (response.success && response.data) {
                    setUser(response.data);
                } else {
                    setUser(null);
                    setAuthError("회원 정보를 확인하지 못했습니다.");
                }

            } catch (err) {
                if (!active) return;

                setUser(null);

                if (err.response?.status !== 401) {
                    setAuthError("인증 상태를 확인하지 못했습니다.");
                }

            } finally {
                if (active) setLoading(false);
            }
        }

        checkAuth();

        return () => {
            active = false;
        };

    // }, []);
    }, [restoreSession]); // 개발 모드 (개발 종료 후 바로 위의 코드로 복원)
    // --------------------------------------------------------------

    // 로그인
    async function login(data) {

        const response = await memberApi.login(data);

        if (response.success) {

            const me = await memberApi.getMe();

            if (!me.success || !me.data) {
                throw new Error("회원 정보를 불러오지 못했습니다.");
            }

            setUser(me.data);
            setAuthError("");
        }

        return response;
    }


    // 로그아웃
    async function logout() {

        // const response = await memberApi.logout();
        // 개발 모드 (개발 종료 후 바로 위의 기존 코드로 복원)
        const response = await logoutSession();
        // ------------------------------------------------------------

        if (response.success) {
            setUser(null);
            setAuthError("");
        }

        return response;
    }

    // 회원 인증 상태 변경
    function updateUser(member) {
        setUser(member);
        setAuthError("");
    }

    return (
        <AuthContext.Provider value={{
            user,
            setUser: updateUser,
            isLoggedIn,
            loading,
            authError,
            login,
            logout
        }}>
            {children}
        </AuthContext.Provider>
    );
}

// 회원 인증 Context 사용
export function useAuth() {
    return useContext(AuthContext);
}