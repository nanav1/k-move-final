import EmptyState from "../../components/EmptyState";
import "./AdminPage.css";

// SCR-018 관리자 회원 관리 화면
export default function AdminUsersPage() {

    return (
        <div className="admin-management">

            <h1>회원 관리</h1>

            <section className="admin-panel">

                <EmptyState
                    message="신고 회원 관리 기능은 추후 제공 예정입니다."
                />

            </section>

        </div>
    );
}