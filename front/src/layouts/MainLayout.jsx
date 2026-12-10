import { Outlet } from "react-router-dom";
import Header from "../components/Header";

//공통레이아웃
export default function MainLayout() {
    return (
        <>
            <Header/>

            <main className="main-content">
                <Outlet />
            </main>
        </>
    );
}