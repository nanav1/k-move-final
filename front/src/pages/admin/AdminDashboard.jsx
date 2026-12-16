
import { Link } from "react-router-dom";

import {
    useAdminDashboardController
} from "../../controllers/admin/useAdminDashboardController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// SCR-017 관리자 대시보드
export default function AdminDashboard() {

    const {
        dashboard,
        loading,
        error,
        collecting,
        loadDashboard,
        handleManualCollection
    } = useAdminDashboardController();


    // 로딩 처리
    if (loading) {
        return <Loading />;
    }

    // 오류 처리
    if (error) {
        return (
            <ErrorMessage
                message={error}
                onRetry={loadDashboard}
            />
        );
    }

    // 데이터 없음
    if (!dashboard) {
        return <EmptyState />;
    }


    const {
        summary,
        apiUsage,
        collectionLogs,
        actionLogs
    } = dashboard;


    return (
        <div className="admin-dashboard">

            <h1>관리자 대시보드</h1>


            {/* ========================================
                1. 서비스 운영 현황
            ======================================== */}

            <div className="dashboard-stats">

                <div className="dashboard-stat">
                    <span>전체 회원</span>
                    <strong>
                        {summary.memberCount.toLocaleString()}
                    </strong>
                </div>

                <div className="dashboard-stat">
                    <span>전체 기록</span>
                    <strong>
                        {summary.reviewCount.toLocaleString()}
                    </strong>
                </div>

                <div className="dashboard-stat">
                    <span>등록 공연</span>
                    <strong>
                        {summary.concertCount.toLocaleString()}
                    </strong>
                </div>

            </div>


            {/* ========================================
                2. 외부 API 호출 현황
            ======================================== */}

            <section className="dashboard-panel">

                <h2>오늘의 외부 API 호출 현황</h2>

                {apiUsage.length === 0 ? (

                    <EmptyState />

                ) : (

                    apiUsage.map(api => {

                        const total =
                            api.successCount + api.failureCount;

                        const successRate = total > 0
                            ? api.successCount / total * 100
                            : 0;

                        return (
                            <div
                                className="dashboard-api-item"
                                key={api.name}
                            >

                                <div className="dashboard-api-row">

                                    <span>{api.name}</span>

                                    <small>
                                        전체 {total} ·
                                        성공 {api.successCount} ·
                                        실패 {api.failureCount}
                                    </small>

                                </div>

                                <div
                                    className="dashboard-api-bar"
                                    role="progressbar"
                                    aria-label={`${api.name} 성공률`}
                                    aria-valuemin={0}
                                    aria-valuemax={100}
                                    aria-valuenow={Math.round(successRate)}
                                >
                                    <div
                                        className="dashboard-api-fill"
                                        style={{
                                            width: `${successRate}%`
                                        }}
                                    />
                                </div>

                            </div>
                        );
                    })

                )}

            </section>


            {/* ========================================
                3. 자동 수집 이력
            ======================================== */}

            <section className="dashboard-panel">

                <div className="dashboard-panel-header">

                    <h2>자동 수집 이력</h2>

                    <button
                        type="button"
                        className="dashboard-primary-button"
                        disabled={collecting}
                        onClick={handleManualCollection}
                    >
                        {collecting
                            ? "수집 처리 중..."
                            : "수동 수집 실행"}
                    </button>

                </div>


                {collectionLogs.length === 0 ? (

                    <EmptyState
                        message="수집 이력이 없습니다."
                    />

                ) : (

                    <div className="dashboard-table-scroll">

                        <table className="dashboard-table">

                            <thead>
                                <tr>
                                    <th>수집 일시</th>
                                    <th>공연 제목</th>
                                    <th>결과</th>
                                    <th>오류 요약</th>
                                </tr>
                            </thead>

                            <tbody>

                                {collectionLogs.map(log => (

                                    <tr key={log.id}>

                                        {/* 수집 일시 */}
                                        <td>{log.executedAt}</td>


                                        {/* 공연 제목 및 수집 출처 */}
                                        <td>

                                            <div className="dashboard-concert-title">

                                                {/* 등록된 공연은 상세 화면 이동 */}
                                                {log.concertId != null ? (

                                                    <Link
                                                        to={`/concerts/${log.concertId}`}
                                                        className="dashboard-concert-link"
                                                    >
                                                        {log.concertTitle ||
                                                            "제목 확인 불가"}
                                                    </Link>

                                                ) : (

                                                    <span>
                                                        {log.concertTitle ||
                                                            "제목 확인 불가"}
                                                    </span>

                                                )}


                                                {/* 수집 출처 */}
                                                <small className="dashboard-collection-source">
                                                    {log.source}
                                                </small>

                                            </div>

                                        </td>


                                        {/* 수집 결과 */}
                                        <td>

                                            <span
                                                className={
                                                    log.status === "SUCCESS"
                                                        ? "dashboard-success"
                                                        : log.status === "FAILED"
                                                            ? "dashboard-failure"
                                                            : "dashboard-pending"
                                                }
                                            >
                                                {log.status === "SUCCESS"
                                                    ? "성공"
                                                    : log.status === "FAILED"
                                                        ? "실패"
                                                        : log.status === "PARTIAL"
                                                            ? "부분 성공"
                                                            : "처리 중"}
                                            </span>

                                        </td>


                                        {/* 오류 요약 */}
                                        <td>
                                            {log.errorMessage || "없음"}
                                        </td>

                                    </tr>

                                ))}

                            </tbody>

                        </table>

                    </div>

                )}

            </section>


            {/* ========================================
                4. 관리자 작업 이력
            ======================================== */}

            <section className="dashboard-panel">

                <h2>최근 관리자 작업 이력</h2>

                {actionLogs.length === 0 ? (

                    <EmptyState
                        message="관리자 작업 이력이 없습니다."
                    />

                ) : (

                    <div className="dashboard-table-scroll">

                        <table className="dashboard-table">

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

                                        <td>{log.executedAt}</td>

                                        <td>{log.adminId}</td>

                                        <td>{log.target}</td>

                                        <td>{log.action}</td>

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
