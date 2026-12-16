import EmptyState from "../../components/EmptyState";
import "./AdminPage.css";

// SCR-019 관리자 게시글 관리 화면
export default function AdminReviewsPage() {

    return (
        <div className="admin-management">

            <h1>게시글 관리</h1>

            <section className="admin-panel">

                <EmptyState
                    message="신고 게시글 관리 기능은 추후 제공 예정입니다."
                />

            </section>

        </div>
    );
}