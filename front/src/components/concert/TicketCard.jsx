// 예매 진행 상태
const statusLabels = {
    UPCOMING: "예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    CHANGED: "변경",
    CANCELLED: "취소"
};

// 예매 공통 컴포넌트
export default function TicketCard({ ticket }) {

    // 예매 시작 일시
    const startDate = ticket.startDate
        ?.replace("T", " ").slice(0, 16) ?? "-";

    // 예매 상태
    const status =
        statusLabels[ticket.status] ?? "미확인";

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