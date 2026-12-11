import { createContext, useContext, useEffect, useState } from "react";
import * as devAuthApi from "../api/devAuthApi";

const DevContext = createContext(null);

// 개발자 기능 활성화 조건
const DEV_TOOLS_ENABLED =
    import.meta.env.DEV &&
    import.meta.env.VITE_DEV_TOOLS === "true";

// 개발 모드 Provider
export function DevProvider({ children }) {

    // 백엔드 개발 모드 사용 가능 여부
    const [available, setAvailable] = useState(false);

    // 개발 모드 확인 중
    const [checking, setChecking] = useState(DEV_TOOLS_ENABLED);

    // 선택된 인증 모드
    const [selectedMode, setSelectedMode] = useState(
        () => sessionStorage.getItem("authMode") === "dev"
    );

    // 현재 간편 인증 모드
    const devMode = available && selectedMode;

    // 백엔드가 개발 모드인지 확인
    useEffect(() => {

        if (!DEV_TOOLS_ENABLED) return;

        let active = true;

        async function checkDevStatus() {
            try {
                const response = await devAuthApi.getStatus();

                if (active) {
                    setAvailable(
                        response.success &&
                        response.data?.enabled === true
                    );
                }

            } catch {
                if (active) setAvailable(false);

            } finally {
                if (active) setChecking(false);
            }
        }

        checkDevStatus();

        return () => {
            active = false;
        };

    }, []);

    // 인증 모드 변경
    function setDevMode(enabled) {

        if (enabled && !available) return;

        setSelectedMode(enabled);

        sessionStorage.setItem(
            "authMode",
            enabled ? "dev" : "normal"
        );
    }

    return (
        <DevContext.Provider value={{
            available,
            checking,
            devMode,
            setDevMode
        }}>
            {children}
        </DevContext.Provider>
    );
}

// 개발 모드 Context 사용
export function useDev() {
    return useContext(DevContext);
}