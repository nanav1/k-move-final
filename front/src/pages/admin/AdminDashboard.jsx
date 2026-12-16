
import { Link } from "react-router-dom";

import {
    useAdminDashboardController
} from "../../controllers/admin/useAdminDashboardController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// ========================================
// 수집 상태 표시명
// ========================================

const collectionStatusLabels = {
    RUNNING: "처리 중",
    SUCCESS: "성공",
    FAILED: "실패",
    PARTIAL: "부분 성공"
};


// ========================================
// 수집 상태 CSS
// ========================================

function getStatusClass(status) {

    if (status === "SUCCESS") {
        return "dashboard-success";
    }

    if (status === "FAILED") {
        return "dashboard-failure";
    }

    return "dashboard-pending";
}


// ========================================
// SCR-017 관리자 대시보드
// ========================================

export default function AdminDashboard() {

    const {

        overview,
        actions,
        collection,

        submitting,
        collecting,
        collectionDisabled,

        handleManualCollection,
        retryCollectionLogs,
        loadMoreCollectionLogs

    } = useAdminDashboardController();


    const summary =
        overview.data?.summary;

    const apiUsage =
        overview.data?.apiUsage ?? [];

    const collectionLogs =
        collection.items ?? [];

    const actionLogs =
        actions.data ?? [];


    return (
        <div className="admin-dashboard">

            <h1>관리자 대시보드</h1>


            {/* ========================================
                1. 서비스 운영 현황
            ======================================== */}

            {overview.loading && !overview.data ? (

                <Loading />

            ) : overview.error ? (

                <ErrorMessage
                    message={overview.error}
                    onRetry={overview.reload}
                />

            ) : summary ? (

                <div className="dashboard-stats">

                    <div className="dashboard-stat">

                        <span>전체 회원</span>

                        <strong>
                            {summary.memberCount
                                .toLocaleString()}
                        </strong>

                    </div>

                    <div className="dashboard-stat">

                        <span>전체 기록</span>

                        <strong>
                            {summary.reviewCount
                                .toLocaleString()}
                        </strong>

                    </div>

                    <div className="dashboard-stat">

                        <span>등록 공연</span>

                        <strong>
                            {summary.concertCount
                                .toLocaleString()}
                        </strong>

                    </div>

                </div>

            ) : (

                <EmptyState
                    message="운영 현황이 없습니다."
                />

            )}


            {/* ========================================
                2. 외부 API 호출 현황
            ======================================== */}

            <section className="dashboard-panel">

                <h2>오늘의 외부 API 호출 현황</h2>

                {overview.loading && !overview.data ? (

                    <Loading />

                ) : overview.error ? (

                    <ErrorMessage
                        message={overview.error}
                        onRetry={overview.reload}
                    />

                ) : apiUsage.length === 0 ? (

                    <EmptyState
                        message="외부 API 호출 이력이 없습니다."
                    />

                ) : (

                    apiUsage.map(api => {

                        const total =
                            api.successCount +
                            api.failureCount;

                        const successRate =
                            total > 0
                                ? api.successCount /
                                    total * 100
                                : 0;

                        return (
                            <div
                                className="dashboard-api-item"
                                key={api.name}
                            >

                                <div className="dashboard-api-row">

                                    <span>
                                        {api.name}
                                    </span>

                                    <small>
                                        전체 {total} ·
                                        성공 {api.successCount} ·
                                        실패 {api.failureCount}
                                    </small>

                                </div>

                                <div
                                    className="dashboard-api-bar"
                                    role="progressbar"
                                    aria-label={
                                        `${api.name} 성공률`
                                    }
                                    aria-valuemin={0}
                                    aria-valuemax={100}
                                    aria-valuenow={
                                        Math.round(successRate)
                                    }
                                >

                                    <div
                                        className="dashboard-api-fill"
                                        style={{
                                            width:
                                                `${successRate}%`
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
                        disabled={collectionDisabled}
                        onClick={handleManualCollection}
                    >

                        {submitting
                            ? "수집 요청 중..."
                            : collecting
                                ? "수집 처리 중..."
                                : collection.running === null
                                    ? "수집 상태 확인 중"
                                    : "수동 수집 실행"}

                    </button>

                </div>


                {/* 수집 상태 확인 오류 */}

                {collection.error && (

                    <ErrorMessage
                        message={collection.error}
                        onRetry={retryCollectionLogs}
                    />

                )}


                {/* 최초 로딩 및 빈 상태 */}

                {collection.loading &&
                    collection.items === null ? (

                    <Loading />

                ) : collectionLogs.length === 0 ? (

                    !collection.error && (

                        <EmptyState
                            message="수집 이력이 없습니다."
                        />

                    )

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

                                        <td>
                                            {log.executedAt}
                                        </td>

                                        <td>

                                            <div className="dashboard-concert-title">

                                                {/* 출처별 수집 실행 이력 */}

                                                {log.entryType === "RUN" ? (

                                                    <>
                                                        <span>
                                                            {log.source} 수집
                                                        </span>

                                                        <small className="dashboard-collection-source">

                                                            전체 {log.collectedCount}건 ·
                                                            신규 {log.createdCount}건 ·
                                                            갱신 {log.updatedCount}건

                                                        </small>
                                                    </>

                                                ) : (

                                                    <>
                                                        {/* 개별 공연 수집 이력 */}

                                                        {log.concertId != null ? (

                                                            <Link
                                                                to={
                                                                    `/concerts/${log.concertId}`
                                                                }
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

                                                        <small className="dashboard-collection-source">
                                                            {log.source}
                                                        </small>
                                                    </>

                                                )}

                                            </div>

                                        </td>

                                        <td>

                                            <span
                                                className={
                                                    getStatusClass(
                                                        log.status
                                                    )
                                                }
                                            >
                                                {collectionStatusLabels[
                                                    log.status
                                                ] ?? "미확인"}
                                            </span>

                                        </td>

                                        <td>
                                            {log.errorMessage || "없음"}
                                        </td>

                                    </tr>

                                ))}

                            </tbody>

                        </table>

                    </div>

                )}


                {/* 수집 이력 더보기 */}

                {collection.hasMore && (

                    <div className="admin-form-actions">

                        <button
                            type="button"
                            className="admin-button"
                            disabled={
                                collection.loading ||
                                submitting
                            }
                            onClick={
                                loadMoreCollectionLogs
                            }
                        >

                            {collection.loading
                                ? "불러오는 중..."
                                : "더보기"}

                        </button>

                    </div>

                )}

            </section>


            {/* ========================================
                4. 관리자 작업 이력
            ======================================== */}

            <section className="dashboard-panel">

                <div className="dashboard-panel-header">

                    <h2>최근 관리자 작업 이력</h2>

                    <Link
                        to="/admin/action-logs"
                        className="admin-button"
                    >
                        전체 보기
                    </Link>

                </div>


                {actions.loading && !actions.data ? (

                    <Loading />

                ) : actions.error ? (

                    <ErrorMessage
                        message={actions.error}
                        onRetry={actions.reload}
                    />

                ) : actionLogs.length === 0 ? (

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
