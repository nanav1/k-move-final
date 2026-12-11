import { BrowserRouter } from "react-router-dom";
import AppRoutes from "./routes/AppRoutes";
import { AuthProvider } from "./contexts/AuthContext";

import "./App.css";

// 개발 모드 (개발 종료 후 제거)
import DevAuthRoot from "./devmode/DevAuthRoot";
// -------------------------------------------

export default function App() {

    // 개발 모드 (개발 종료 후 제거)
    if (DEV_TOOLS_ENABLED) {
        return renderDevApp();
    }
    // ----------------------------------------------

    return (
        <BrowserRouter>
            <AuthProvider>
                <AppRoutes />
            </AuthProvider>
        </BrowserRouter>
    );
}






// ------------------------------------------------------------
// 개발 모드 (개발 종료 후 제거)
// ------------------------------------------------------------

const DEV_TOOLS_ENABLED =
    import.meta.env.DEV &&
    import.meta.env.VITE_DEV_TOOLS === "true";

// 개발용 애플리케이션 구성
function renderDevApp() {

    return (
        <BrowserRouter>
            <DevAuthRoot>
                <AppRoutes />
            </DevAuthRoot>
        </BrowserRouter>
    );
}