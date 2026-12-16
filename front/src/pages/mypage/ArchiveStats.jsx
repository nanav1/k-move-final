import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// 개인 활동 통계 컴포넌트
export default function ArchiveStats({
    stats,
    loading,
    error,
    onRetry
}) {

    if (loading) {
        return (
            <section className="archive-stats-section">
                <Loading />
            </section>
        );
    }

    if (error) {
        return (
            <section className="archive-stats-section">
                <ErrorMessage
                    message={error}
                    onRetry={onRetry}
                />
            </section>
        );
    }

    if (!stats) return null;


    // 통계 항목
    const items = [
        {
            key: "favorite",
            label: "관심 아티스트",
            count: stats.favoriteCount,
            unit: "명"
        },
        {
            key: "record",
            label: "개인 기록",
            count: stats.recordCount,
            unit: "건"
        },
        {
            key: "upcoming",
            label: "예정 공연",
            count: stats.upcomingCount,
            unit: "회"
        },
        {
            key: "attended",
            label: "다녀온 공연",
            count: stats.attendedCount,
            unit: "회"
        }
    ];


    return (
        <section
            className="archive-stats-section"
            aria-label="개인 활동 통계"
        >

            <div className="archive-stats-grid">

                {items.map(item => (

                    <div
                        key={item.key}
                        className="archive-stat-card"
                    >

                        {/* 통계 항목명 */}
                        <span className="archive-stat-label">
                            {item.label}
                        </span>

                        {/* 통계 수치 및 단위 */}
                        <div className="archive-stat-value">

                            <strong>
                                {item.count ?? "-"}
                            </strong>

                            {item.count != null && (
                                <span>{item.unit}</span>
                            )}

                        </div>

                    </div>

                ))}

            </div>

            {/* 일부 데이터 조회 불가 안내 */}
            {stats.partial && (
                <p className="archive-notice">
                    일부 활동 통계를 불러올 수 없습니다.
                </p>
            )}

        </section>
    );
}