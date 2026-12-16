
import {
    useAdminConcertsController
} from "../../controllers/admin/useAdminConcertsController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// ========================================
// SCR-020 관리자 공연 관리 화면
// ========================================

export default function AdminConcertsPage() {

    const {

        concerts,

        filter,

        setFilter,

        totalCount,

        unlinkedCount,

        loading,

        error,

        loadConcerts,

        moveToCreate,

        moveToEdit

    } = useAdminConcertsController();


    return (
        <div className="admin-management">

            {/* ========================================
                1. 페이지 제목 및 공연 등록
            ======================================== */}

            <div className="admin-page-header">

                <h1>공연 관리</h1>

                <button
                    type="button"
                    className="admin-button admin-button-primary"
                    onClick={moveToCreate}
                >
                    + 공연 등록
                </button>

            </div>


            <section className="admin-panel">

                {/* ========================================
                    2. 공연 목록 필터
                ======================================== */}

                <div className="admin-tabs">

                    <button
                        type="button"
                        className={
                            `admin-tab ${
                                filter === "ALL"
                                    ? "active"
                                    : ""
                            }`
                        }
                        aria-pressed={
                            filter === "ALL"
                        }
                        onClick={() =>
                            setFilter("ALL")
                        }
                    >

                        전체 공연 ({
                            totalCount?.toLocaleString()
                            ?? "-"
                        })

                    </button>


                    <button
                        type="button"
                        className={
                            `admin-tab ${
                                filter === "UNLINKED"
                                    ? "active"
                                    : ""
                            }`
                        }
                        aria-pressed={
                            filter === "UNLINKED"
                        }
                        onClick={() =>
                            setFilter("UNLINKED")
                        }
                    >

                        미연계 공연 ({
                            unlinkedCount?.toLocaleString()
                            ?? "-"
                        })

                    </button>

                </div>


                {/* ========================================
                    3. 공연 목록 조회 상태
                ======================================== */}

                {loading ? (

                    <Loading
                        message="공연 목록을 조회 중입니다."
                    />

                ) : error ? (

                    <ErrorMessage
                        message={error}
                        onRetry={loadConcerts}
                    />

                ) : concerts.length === 0 ? (

                    <EmptyState
                        message={
                            filter === "UNLINKED"
                                ? "미연계 공연이 없습니다."
                                : "등록된 공연이 없습니다."
                        }
                    />

                ) : (

                    <div className="admin-table-scroll">

                        <table className="admin-table">

                            <thead>

                                <tr>

                                    <th>공연명</th>

                                    <th>아티스트</th>

                                    <th>공연일</th>

                                    <th>연계 상태</th>

                                    <th>관리</th>

                                </tr>

                            </thead>


                            <tbody>

                                {concerts.map(concert => {

                                    // 서버 연계 상태 사용
                                    const linked =
                                        concert.linkStatus ===
                                        "LINKED";


                                    // 아티스트 이름 표시
                                    const artistNames =
                                        concert.artists

                                            .map(artist =>
                                                artist.name
                                            )

                                            .filter(Boolean)

                                            .join(", ");


                                    // 공연 기간 표시
                                    const concertDate =

                                        concert.startDate &&

                                        concert.endDate &&

                                        concert.startDate !==
                                            concert.endDate

                                            ? `${concert.startDate} ~ ${concert.endDate}`

                                            : concert.startDate ||

                                              concert.endDate ||

                                              "미확인";


                                    return (

                                        <tr key={concert.concertId}>

                                            {/* 공연명 */}

                                            <td>

                                                {concert.title ||
                                                    "제목 미확인"}

                                            </td>


                                            {/* 아티스트 */}

                                            <td>

                                                {artistNames ||
                                                    "미확인"}

                                            </td>


                                            {/* 공연일 */}

                                            <td>

                                                {concertDate}

                                            </td>


                                            {/* 아티스트 연계 상태 */}

                                            <td>

                                                <span
                                                    className={
                                                        linked

                                                            ? "admin-status-success"

                                                            : "admin-status-warning"
                                                    }
                                                >

                                                    {linked

                                                        ? "연계 완료"

                                                        : concert.linkStatus === "UNLINKED"

                                                            ? "미연계"

                                                            : "미확인"}

                                                </span>

                                            </td>


                                            {/* 공연 수정 화면 이동 */}

                                            <td>

                                                <button
                                                    type="button"

                                                    className="admin-button"

                                                    onClick={() =>

                                                        moveToEdit(
                                                            concert.concertId
                                                        )

                                                    }
                                                >

                                                    수정

                                                </button>

                                            </td>

                                        </tr>

                                    );
                                })}

                            </tbody>

                        </table>

                    </div>

                )}

            </section>

        </div>
    );
}
