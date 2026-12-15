import { useLocation, useNavigate, matchPath } from "react-router-dom";

import { devScreens, devDefaultParams } from "../config/devScreens";

import "./DevScreenList.css";


// 화면 접근 권한 분류
const groups = [
    { access: "PUBLIC", name: "공개 화면" },
    { access: "USER", name: "회원 전용 화면" },
    { access: "ADMIN", name: "관리자 전용 화면" },
];


// 개발용 화면 목록
export default function DevScreenList({ onClose }) {

    const navigate = useNavigate();
    const location = useLocation();


    // 화면 이동
    const moveToScreen = (screen) => {

        let path = screen.path;

        const params = path.match(/:\w+/g) ?? [];

        for (const param of params) {

            const paramName = param.slice(1);

            const value = screen.params?.[paramName]
                ?? devDefaultParams[paramName]
                ?? "1";

            path = path.replace(
                param,
                encodeURIComponent(String(value))
            );
        }

        if (screen.query) {

            const query = new URLSearchParams(screen.query);

            path += `?${query.toString()}`;
        }

        navigate(path);
    };


    // 현재 화면 확인
    const isActiveScreen = (screen) => {

        const matched = matchPath(
            {
                path: screen.path,
                end: true,
            },
            location.pathname
        );

        if (!matched) return false;

        if (!screen.query) return true;

        const query = new URLSearchParams(
            location.search
        );

        // 화면 유형 구분
        if (screen.query.type) {
            return query.get("type") === screen.query.type;
        }

        return true;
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

                {groups.map((group) => (

                    <section
                        key={group.access}
                        className="dev-screen-group"
                    >

                        <h4>{group.name}</h4>

                        {devScreens
                            .filter((screen) =>
                                screen.access === group.access
                            )
                            .map((screen) => (

                                <button
                                    key={`${screen.path}-${screen.name}`}
                                    type="button"
                                    className={
                                        isActiveScreen(screen)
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