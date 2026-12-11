import { AuthProvider } from "../contexts/AuthContext";
import { DevProvider, useDev } from "./contexts/DevContext";
import DevPanel from "./components/DevPanel";

import * as memberApi from "../api/memberApi";
import * as devAuthApi from "./api/devAuthApi";

// 개발 모드 인증 연결
function DevAuthContent({ children }) {

    const { checking, devMode } = useDev();

    // 백엔드 개발 모드 확인 대기
    if (checking) return null;

    // 인증 모드에 따른 회원 정보 조회 API 선택
    const restoreSession = devMode
        ? devAuthApi.getMe
        : memberApi.getMe;

    // 인증 모드에 따른 로그아웃 API 선택
    const logoutSession = devMode
        ? devAuthApi.logout
        : memberApi.logout;

    return (
        <AuthProvider
            restoreSession={restoreSession}
            logoutSession={logoutSession}
        >
            {children}
            <DevPanel />
        </AuthProvider>
    );
}

// 개발 모드 최상위 컴포넌트
export default function DevAuthRoot({ children }) {

    return (
        <DevProvider>
            <DevAuthContent>
                {children}
            </DevAuthContent>
        </DevProvider>
    );
}