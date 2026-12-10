import { Outlet } from "react-router-dom";

//관리자레이아웃
export default function AdminLayout() {
    return (
        <div>
            <aside>
                관리자 메뉴
            </aside>

            <main>
                <Outlet />
            </main>
        </div>
    );
}