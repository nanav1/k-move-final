import { useState } from "react";
import { Collapsible, Switch } from "radix-ui";
import { useDevAuthController } from "../controller/useDevAuthController";
import "./DevPanel.css";

// 개발자 전용 패널
export default function DevPanel() {

    const {
        user,
        available,
        devMode,
        loading,
        error,
        login,
        logout,
        changeMode
    } = useDevAuthController();

    const [expanded, setExpanded] = useState(true);

    // 개발자 기능 사용 불가
    if (!available) return null;

    return (
        <Collapsible.Root
            asChild
            open={expanded}
            onOpenChange={setExpanded}
        >
            <aside className="dev-panel">

                {/* 패널 헤더 */}
                <div className="dev-panel-header">

                    <span>DEV MODE</span>

                    <Collapsible.Trigger
                        type="button"
                        aria-label={expanded ? "패널 접기" : "패널 펼치기"}
                    >
                        {expanded ? "−" : "+"}
                    </Collapsible.Trigger>

                </div>

                <Collapsible.Content>

                    <div className="dev-panel-body">

                        {/* 인증 모드 전환 */}
                        <div className="dev-panel-section">

                            <span>개발 모드</span>

                            <Switch.Root
                                type="button"
                                className="dev-toggle"
                                checked={devMode}
                                disabled={loading}
                                onCheckedChange={changeMode}
                                aria-label="간편 인증"
                            >
                                <Switch.Thumb>
                                    {devMode ? "ON" : "OFF"}
                                </Switch.Thumb>
                            </Switch.Root>

                        </div>

                        {/* 현재 인증 상태 */}
                        <div className="dev-panel-status">

                            <span>현재 계정</span>

                            <strong>
                                {user?.role ?? "GUEST"}
                            </strong>

                            {user && (
                                <small>{user.nickname}</small>
                            )}

                        </div>

                        {/* 간편 인증 버튼 */}
                        {devMode && (
                            <div className="dev-panel-actions">

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={() => login("USER")}
                                >
                                    회원 로그인
                                </button>

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={() => login("ADMIN")}
                                >
                                    관리자 로그인
                                </button>

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={logout}
                                >
                                    로그아웃
                                </button>

                            </div>
                        )}

                        {!devMode && (
                            <p className="dev-panel-guide">
                                일반 유저 모드
                            </p>
                        )}

                        {loading && (
                            <p className="dev-panel-guide">
                                처리 중...
                            </p>
                        )}

                        {error && (
                            <p className="dev-panel-error" role="alert">
                                {error}
                            </p>
                        )}

                    </div>

                </Collapsible.Content>

            </aside>
        </Collapsible.Root>
    );
}