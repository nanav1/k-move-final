
import {
    useAdminActionLogsController
} from "../../controllers/admin/useAdminActionLogsController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// 관리자 작업 이력 화면
export default function AdminActionLogsPage() {

    const {
        actionLogs,
        loading,
        error,
        loadActionLogs
    } = useAdminActionLogsController();


    return (
        <div className="admin-management">

            <h1>관리자 작업 이력</h1>

            <section className="admin-panel">

                {/* 조회 상태 처리 */}

                {loading ? (

                    <Loading />

                ) : error ? (

                    <ErrorMessage
                        message={error}
                        onRetry={loadActionLogs}
                    />

                ) : actionLogs.length === 0 ? (

                    <EmptyState
                        message="관리자 작업 이력이 없습니다."
                    />

                ) : (

                    <div className="admin-table-scroll">

                        <table className="admin-table">

                            <thead>

                                <tr>
                                    <th>실행 일시</th>
                                    <th>관리자 ID</th>
                                    <th>작업 대상</th>
                                    <th>작업 내용</th>
                                </tr>

                            </thead>

                            <tbody>

                                {actionLogs.map(log => (

                                    <tr key={log.id}>

                                        <td>
                                            {log.executedAt}
                                        </td>

                                        <td>
                                            {log.adminId}
                                        </td>

                                        <td>
                                            {log.target}
                                        </td>

                                        <td>
                                            {log.action}
                                        </td>

                                    </tr>

                                ))}

                            </tbody>

                        </table>

                    </div>

                )}

            </section>

        </div>
    );
}
