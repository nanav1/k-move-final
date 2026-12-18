import { useEffect, useState } from "react";
import client from "../../api/client";
import EmptyState from "../../components/EmptyState";
import ErrorMessage from "../../components/ErrorMessage";
import Loading from "../../components/Loading";
import "./AdminPage.css";

const PAGE_SIZE = 20;

export default function AdminUsersPage() {
    const [searchText, setSearchText] = useState("");
    const [keyword, setKeyword] = useState("");
    const [page, setPage] = useState(1);
    const [reload, setReload] = useState(0);
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [actionError, setActionError] = useState("");
    const [updatingId, setUpdatingId] = useState(null);

    useEffect(() => {
        const controller = new AbortController();

        async function load() {
            setLoading(true);
            setError("");

            try {
                const response = await client.get("/admin/users", {
                    params: { keyword, page, limit: PAGE_SIZE },
                    signal: controller.signal
                });

                if (!controller.signal.aborted) {
                    setData(response.data.data);
                }
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.response?.data?.message || "회원 목록을 불러오지 못했습니다.");
                }
            } finally {
                if (!controller.signal.aborted) {
                    setLoading(false);
                }
            }
        }

        load();
        return () => controller.abort();
    }, [keyword, page, reload]);

    function search(event) {
        event.preventDefault();
        setActionError("");
        setPage(1);
        setKeyword(searchText.trim());
        setReload(value => value + 1);
    }

    async function changeStatus(member) {
        if (updatingId !== null) return;

        const suspending = member.status === "ACTIVE";
        const status = suspending ? "SUSPENDED" : "ACTIVE";
        const action = suspending ? "이용 정지" : "정지 해제";

        if (!window.confirm(`${member.nickname} 회원을 ${action}할까요?`)) return;

        setUpdatingId(member.id);
        setActionError("");

        try {
            const response = await client.patch(`/admin/users/${member.id}/status`, { status });
            const updated = response.data.data;

            setData(previous => ({
                ...previous,
                items: previous.items.map(item => item.id === updated.id ? updated : item)
            }));
        } catch (err) {
            setActionError(err.response?.data?.message || "회원 상태를 변경하지 못했습니다.");
        } finally {
            setUpdatingId(null);
        }
    }

    const busy = loading || updatingId !== null;

    return (
        <div className="admin-management">
            <h1>회원 관리</h1>

            <section className="admin-panel">
                <form className="admin-search" onSubmit={search}>
                    <input
                        type="search"
                        aria-label="이메일 또는 닉네임"
                        placeholder="이메일 또는 닉네임"
                        maxLength={255}
                        value={searchText}
                        onChange={event => setSearchText(event.target.value)}
                    />
                    <button className="admin-button" type="submit" disabled={busy}>
                        검색
                    </button>
                </form>

                {actionError && <ErrorMessage message={actionError} />}

                {loading ? (
                    <Loading />
                ) : error ? (
                    <ErrorMessage
                        message={error}
                        onRetry={() => setReload(value => value + 1)}
                    />
                ) : data?.items.length ? (
                    <>
                        <p>{data.totalCount.toLocaleString("ko-KR")}명</p>
                        <div className="dashboard-table-scroll">
                            <table className="admin-table">
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>이메일</th>
                                        <th>닉네임</th>
                                        <th>가입일</th>
                                        <th>이용 상태</th>
                                        <th>관리</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {data.items.map(member => (
                                        <tr key={member.id}>
                                            <td>{member.id}</td>
                                            <td>{member.email}</td>
                                            <td>{member.nickname}</td>
                                            <td>{member.createdAt?.slice(0, 10) ?? "-"}</td>
                                            <td>
                                                {member.status === "SUSPENDED" ? "이용 정지" : "정상"}
                                                {!member.emailVerified && " · 이메일 미인증"}
                                            </td>
                                            <td>
                                                {member.role === "ADMIN" ? "관리자" : (
                                                    <button
                                                        className="admin-button"
                                                        type="button"
                                                        disabled={busy}
                                                        onClick={() => changeStatus(member)}
                                                    >
                                                        {updatingId === member.id ? "처리 중" :
                                                            member.status === "SUSPENDED" ? "정지 해제" : "이용 정지"}
                                                    </button>
                                                )}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </>
                ) : (
                    <EmptyState message="조건에 맞는 회원이 없습니다." />
                )}

                {!error && (page > 1 || data?.hasMore) && (
                    <div className="admin-form-actions">
                        <button
                            className="admin-button"
                            type="button"
                            disabled={busy || page === 1}
                            onClick={() => setPage(value => value - 1)}
                        >
                            이전
                        </button>
                        <span>{page}페이지</span>
                        <button
                            className="admin-button"
                            type="button"
                            disabled={busy || !data?.hasMore}
                            onClick={() => setPage(value => value + 1)}
                        >
                            다음
                        </button>
                    </div>
                )}
            </section>
        </div>
    );
}