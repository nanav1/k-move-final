import { useState } from "react";
import { useAuth } from "../../contexts/AuthContext";
import { useDev } from "../contexts/DevContext";
import * as devAuthApi from "../api/devAuthApi";

// 개발용 인증 Controller
export function useDevAuthController() {

    const { user, setUser } = useAuth();
    const { available, devMode, setDevMode } = useDev();

    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    // 개발용 간편 로그인
    async function login(role) {

        if (!available || !devMode || loading) return;

        setLoading(true);
        setError("");

        try {
            const response = await devAuthApi.login(role);

            if (!response.success || !response.data) {
                throw new Error("로그인에 실패했습니다.");
            }

            setUser(response.data);

        } catch {
            setError("개발용 로그인에 실패했습니다.");

        } finally {
            setLoading(false);
        }
    }

    // 개발용 로그아웃
    async function logout() {

        if (!available || !devMode || loading) return;

        setLoading(true);
        setError("");

        try {
            await devAuthApi.logout();
            setUser(null);

        } catch {
            setError("로그아웃에 실패했습니다.");

        } finally {
            setLoading(false);
        }
    }

    // 인증 모드 전환
    async function changeMode(enabled) {

        if (!available || loading || enabled === devMode) return;

        setLoading(true);
        setError("");

        try {
            // 기존 인증 세션 제거
            await devAuthApi.logout();
            setUser(null);

            // 인증 모드 변경
            setDevMode(enabled);

        } catch {
            setError("인증 모드 전환에 실패했습니다.");

        } finally {
            setLoading(false);
        }
    }

    return {
        user,
        available,
        devMode,
        loading,
        error,
        login,
        logout,
        changeMode
    };
}