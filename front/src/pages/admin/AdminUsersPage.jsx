
import {
    useAdminUsersController
} from "../../controllers/admin/useAdminUsersController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./AdminPage.css";


// SCR-018 관리자 회원 관리 화면
export default function AdminUsersPage() {

    const {
        members,
        keyword,
        setKeyword,

        loading,
        error,
        updatingId,

        handleSearch,
        handleChangeStatus,
        handleRetry
    } = useAdminUsersController();


    return (
        <div className="admin-management">

            <h1>회원 관리</h1>

            <section className="admin-panel">

                {/* 1. 회원 검색 */}

                <form
                    className="admin-search"
                    onSubmit={handleSearch}
                >
                    <input
                        type="search"
                        placeholder="이메일 또는 닉네임"
                        aria-label="이메일 또는 닉네임 검색"
                        value={keyword}
                        onChange={event =>
                            setKeyword(event.target.value)
                        }
                    />

                    <button
                        type="submit"
                        className="admin-button admin-button-primary"
                        disabled={loading || updatingId !== null}
                    >
                        검색
                    </button>

                </form>


                {/* 2. 회원 목록 */}

                {loading ? (

                    <Loading />

                ) : error ? (

                    <ErrorMessage
                        message={error}
                        onRetry={handleRetry}
                    />

                ) : members.length === 0 ? (

                    <EmptyState
                        message="조회된 회원이 없습니다."
                    />

                ) : (

                    <div className="admin-table-scroll">

                        <table className="admin-table">

                            <thead>
                                <tr>
                                    <th>ID</th>
                                    <th>이메일</th>
                                    <th>닉네임</th>
                                    <th>가입일</th>
                                    <th>상태</th>
                                    <th>관리</th>
                                </tr>
                            </thead>

                            <tbody>

                                {members.map(member => {

                                    const isActive =
                                        member.status === "ACTIVE";

                                    const isSuspended =
                                        member.status === "SUSPENDED";

                                    return (
                                        <tr key={member.id}>

                                            <td>{member.id}</td>

                                            <td>{member.email}</td>

                                            <td>{member.nickname}</td>

                                            <td>{member.createdAt}</td>


                                            {/* 회원 이용 상태 */}

                                            <td>
                                                <span
                                                    className={
                                                        isActive
                                                            ? "admin-status-success"
                                                            : isSuspended
                                                                ? "admin-status-danger"
                                                                : ""
                                                    }
                                                >
                                                    {isActive
                                                        ? "정상"
                                                        : isSuspended
                                                            ? "정지"
                                                            : member.status}
                                                </span>
                                            </td>


                                            {/* 이용 정지 및 해제 */}

                                            <td>
                                                <button
                                                    type="button"
                                                    className={
                                                        `admin-button ${
                                                            isActive
                                                                ? "admin-button-danger"
                                                                : ""
                                                        }`
                                                    }
                                                    disabled={
                                                        updatingId !== null ||
                                                        (!isActive && !isSuspended)
                                                    }
                                                    onClick={() =>
                                                        handleChangeStatus(member)
                                                    }
                                                >
                                                    {updatingId === member.id
                                                        ? "처리 중"
                                                        : isActive
                                                            ? "정지"
                                                            : isSuspended
                                                                ? "해제"
                                                                : "-"}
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
