import { Link } from "react-router-dom";


// 예매 진행 상태
const statusLabels = {
    UPCOMING: "예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    CHANGED: "변경",
    CANCELLED: "취소"
};


// 예매 공통 컴포넌트
export default function TicketCard({
    ticket,
    home = false
}) {

    if (!ticket) return null;


    // 예매 시작 일시
    const startDate = ticket.startDate
        ?.replace("T", " ").slice(0, 16) ?? "-";

    // 예매 상태
    const status =
        statusLabels[ticket.status] ?? "미확인";


    // ========================================
    // 메인 화면 모드 (SCR-001)
    // ========================================

    if (home) {

        const content = (
            <>
                {/* 아티스트 프로필 이미지 */}
                <div className="home-card-image">

                    {ticket.artistImageUrl && (
                        <img
                            key={ticket.artistImageUrl}
                            src={ticket.artistImageUrl}
                            alt={ticket.artistName}
                            onError={e => {
                                e.currentTarget.style.display = "none";
                            }}
                        />
                    )}

                </div>


                {/* 예매 정보 */}
                <div className="home-card-info">

                    {/* 예매 일시 */}
                    <span className="home-card-date">
                        {startDate}
                    </span>

                    {/* 아티스트명 */}
                    <strong>
                        {ticket.artistName ?? "-"}
                    </strong>

                    {/* 예매 유형 */}
                    <span>
                        {ticket.type ?? "-"}
                    </span>

                </div>
            </>
        );


        // 공연 상세 화면 이동
        return ticket.concertId ? (

            <Link
                to={`/concerts/${ticket.concertId}`}
                className="home-schedule-card"
            >
                {content}
            </Link>

        ) : (

            <div className="home-schedule-card">
                {content}
            </div>

        );
    }


    // ========================================
    // 공연 상세 화면 모드 (SCR-007)
    // ========================================

    return (
        <tr className="ticket-row">

            {/* 예매 유형 */}
            <td>{ticket.type ?? "-"}</td>


            {/* 예매 일시 */}
            <td>{startDate}</td>


            {/* 예매처 */}
            <td>
                {ticket.bookingUrl ? (

                    <a
                        href={ticket.bookingUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="ticket-booking-link"
                    >
                        {ticket.platform ?? "예매처"}
                    </a>

                ) : (

                    <span>{ticket.platform ?? "-"}</span>

                )}
            </td>


            {/* 예매 상태 */}
            <td className="ticket-status">
                {status}
            </td>

        </tr>
    );
}