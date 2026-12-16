
import {
    useAdminActionLogsController
} from "../../controllers/admin/useAdminActionLogsController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// ========================================
// 관리자 작업 이력 화면
// ========================================

export default function AdminActionLogsPage() {

    const {

        actionLogs,

        hasMore,

        loading,

        loadingMore,

        error,

        moreError,

        loadActionLogs,

        loadMoreActionLogs

    } = useAdminActionLogsController();


    return (

        <div className="admin-management">

            <h1>관리자 작업 이력</h1>

            <section className="admin-panel">

                {/* ========================================
                    1. 최초 조회 상태
                ======================================== */}

                {loading ? (

                    <Loading
                        message="관리자 작업 이력을 조회 중입니다."
                    />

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

                    <>

                        {/* ========================================
                            2. 관리자 작업 이력 테이블
                        ======================================== */}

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

                                            {/* 실행 일시 */}

                                            <td>
                                                {log.executedAt}
                                            </td>


                                            {/* 관리자 ID */}

                                            <td>
                                                {log.adminId}
                                            </td>


                                            {/* 작업 대상 */}

                                            <td>
                                                {log.target}
                                            </td>


                                            {/* 작업 내용 */}

                                            <td>
                                                {log.action}
                                            </td>

                                        </tr>

                                    ))}

                                </tbody>

                            </table>

                        </div>


                        {/* ========================================
                            3. 추가 조회 실패
                            기존 작업 이력 목록 유지
                        ======================================== */}

                        {moreError && (

                            <ErrorMessage

                                message={moreError}

                                onRetry={loadMoreActionLogs}

                            />

                        )}


                        {/* ========================================
                            4. 작업 이력 더보기
                        ======================================== */}

                        {hasMore && !moreError && (

                            <div className="admin-form-actions">

                                <button

                                    type="button"

                                    className="admin-button"

                                    disabled={loadingMore}

                                    onClick={loadMoreActionLogs}

                                >

                                    {loadingMore

                                        ? "불러오는 중..."

                                        : "더보기"}

                                </button>

                            </div>

                        )}

                    </>

                )}

            </section>

        </div>

    );
}
