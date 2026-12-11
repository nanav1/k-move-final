import { Outlet } from "react-router-dom";
import Header from "../components/Header";

//관리자레이아웃
export default function AdminLayout() {
    return (
        <>
            <Header />

            <div>
                <aside>
                    관리자 메뉴
                </aside>

                <main className="main-content">
                    <Outlet />
                </main>
            </div>
        </>
    );
}