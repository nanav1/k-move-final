import { Link } from "react-router-dom";
import {
    CalendarDays,
    Ticket,
    ChevronRight
} from "lucide-react";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";


// 예정 일정 공통 목록
function UpcomingList({
    title,
    items,
    type
}) {

    const isConcert = type === "concert";

    const ItemIcon = isConcert
        ? CalendarDays
        : Ticket;


    return (
        <section className="archive-upcoming-panel">

            <h2>{title}</h2>

            {items.length === 0 ? (

                <EmptyState
                    message={
                        isConcert
                            ? "예정된 공연이 없습니다."
                            : "예정된 예매가 없습니다."
                    }
                />

            ) : (

                <div className="archive-upcoming-list">

                    {items.slice(0, 3).map(item => {

                        // 일정 ID
                        const itemId = isConcert
                            ? item.sessionId
                            : item.ticketSaleId;


                        // 일정 날짜 및 시간
                        const date = isConcert
                            ? [
                                item.concertDate,
                                item.startTime?.slice(0, 5)
                            ].filter(Boolean).join(" ")
                            : item.startAt
                                ?.replace("T", " ")
                                .slice(0, 16);


                        // 공연장 또는 예매 유형
                        const description = isConcert
                            ? item.venue
                            : item.saleType;


                        return (

                            <Link
                                key={itemId}
                                to={`/concerts/${item.concertId}`}
                                className="archive-upcoming-item"
                            >

                                {/* 아티스트 이미지 */}
                                <div className="archive-upcoming-image">

                                    {item.artistImageUrl ? (

                                        <img
                                            src={item.artistImageUrl}
                                            alt={item.artistName ?? ""}
                                            loading="lazy"
                                        />

                                    ) : (

                                        <ItemIcon size={22} />

                                    )}

                                </div>


                                {/* 일정 정보 */}
                                <div className="archive-upcoming-info">

                                    <strong>
                                        {item.artistName || item.title}
                                    </strong>

                                    <span>
                                        {[
                                            date,
                                            description
                                        ].filter(Boolean).join(" · ")}
                                    </span>

                                </div>

                                <ChevronRight size={16} />

                            </Link>

                        );
                    })}

                </div>

            )}

        </section>
    );
}


// 다가오는 공연 및 예매
export default function ArchiveUpcoming({
    upcoming,
    loading,
    error,
    onRetry
}) {

    if (loading) {
        return <Loading />;
    }

    if (error) {
        return (
            <ErrorMessage
                message={error}
                onRetry={onRetry}
            />
        );
    }

    if (!upcoming) return null;


    return (
        <section className="archive-upcoming-section">

            <div className="archive-upcoming-grid">

                {/* 다가오는 공연 */}
                <UpcomingList
                    title="다가오는 공연"
                    items={upcoming.concerts}
                    type="concert"
                />

                {/* 다가오는 예매 */}
                <UpcomingList
                    title="다가오는 예매"
                    items={upcoming.tickets}
                    type="ticket"
                />

            </div>


            {/* 일부 데이터 조회 불가 안내 */}
            {upcoming.partial && (
                <p className="archive-notice">
                    일부 예정 일정을 불러올 수 없습니다.
                </p>
            )}

        </section>
    );
}