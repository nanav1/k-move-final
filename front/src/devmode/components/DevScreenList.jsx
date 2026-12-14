import { useLocation, useNavigate, matchPath } from "react-router-dom";
import { devScreens, devDefaultParams } from "../config/devScreens";
import "./DevScreenList.css";

// 화면 접근 권한 분류
const groups = [
    { access: "PUBLIC", name: "공개 화면" },
    { access: "USER", name: "회원 전용 화면" },
    { access: "ADMIN", name: "관리자 전용 화면" }
];

// 개발용 화면 목록
export default function DevScreenList({ onClose }) {

    const navigate = useNavigate();
    const location = useLocation();

    // 화면 이동
    const moveToScreen = (screen) => {

        let path = screen.path;

        // 동적 경로 처리
        const params = path.match(/:\w+/g) ?? [];

        for (const param of params) {

            const paramName = param.slice(1);

            // 기본값이 있으면 사용, 없으면 직접 입력
            const value = devDefaultParams[paramName]
                || window.prompt(`${paramName} 값을 입력하세요.`);

            if (!value?.trim()) return;

            path = path.replace(
                param,
                encodeURIComponent(value.trim())
            );
        }

        navigate(path);
    };

    return (
        <aside className="dev-screen-list">

            {/* 화면 목록 헤더 */}
            <div className="dev-screen-list-header">

                <span>SCREEN LIST</span>

                <button
                    type="button"
                    onClick={onClose}
                    aria-label="화면 목록 닫기"
                >
                    ×
                </button>

            </div>

            {/* 화면 목록 */}
            <div className="dev-screen-list-body">

                {groups.map(group => (
                    <section
                        key={group.access}
                        className="dev-screen-group"
                    >

                        <h4>{group.name}</h4>

                        {devScreens
                            .filter(screen =>
                                screen.access === group.access
                            )
                            .map(screen => (
                                <button
                                    key={screen.path}
                                    type="button"
                                    className={
                                        matchPath(
                                            {
                                                path: screen.path,
                                                end: true
                                            },
                                            location.pathname
                                        )
                                            ? "dev-screen-item active"
                                            : "dev-screen-item"
                                    }
                                    onClick={() =>
                                        moveToScreen(screen)
                                    }
                                    title={screen.path}
                                >
                                    <span className="dev-screen-id">
                                        {screen.id}
                                    </span>

                                    <span className="dev-screen-name">
                                        {screen.name}
                                    </span>

                                    <span className="dev-screen-arrow">
                                        ›
                                    </span>
                                </button>
                            ))}

                    </section>
                ))}

            </div>

        </aside>
    );
}