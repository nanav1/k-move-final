
import { Link } from "react-router-dom";


// ========================================
// 예매 진행 상태
// ========================================

const statusLabels = {
    UPCOMING: "예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    CANCELED: "취소",
    UNKNOWN: "미확인",

    // 기존 응답과의 호환성 유지
    CHANGED: "변경",
    CANCELLED: "취소"
};


// ========================================
// 예매 유형 표시명
// ========================================

const ticketTypeLabels = {
    PRESALE: "선예매",
    GENERAL: "일반예매",
    OTHER: "기타"
};


// ========================================
// 예매 일시 변환
// ========================================

function formatDateTime(value) {

    if (!value) return null;

    return value.replace("T", " ").slice(0, 16);

}


// ========================================
// 티켓 가격 변환
// ========================================

function formatPrice(price, currency) {

    if (price == null) return "미등록";

    const amount = price.toLocaleString("ko-KR");

    if (currency === "KRW") {
        return `${amount}원`;
    }

    return [amount, currency]
        .filter(Boolean)
        .join(" ");

}


// ========================================
// 외부 예매 URL 확인
// ========================================

function getBookingUrl(value) {

    if (!value) return null;

    try {

        const url = new URL(value);

        if (
            url.protocol === "https:" ||
            url.protocol === "http:"
        ) {
            return url.href;
        }

    } catch {

        return null;

    }

    return null;
}


// 예매 공통 컴포넌트
export default function TicketCard({

    ticket,
    home = false

}) {

    if (!ticket) return null;


    // 예매 시작 및 종료 일시
    const startDate =
        formatDateTime(ticket.startDate);

    const endDate =
        formatDateTime(ticket.endDate);


    // 예매 상태
    const status =
        statusLabels[ticket.status] ?? "미확인";


    // 예매 유형
    const ticketType =
        ticketTypeLabels[ticket.type] ??
        ticket.type ??
        "-";


    // 예매처별 티켓 가격
    const prices = ticket.prices ?? [];


    // 외부 예매 링크
    const bookingUrl =
        getBookingUrl(ticket.bookingUrl);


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

                            alt={ticket.artistName ?? ""}

                            onError={e => {
                                e.currentTarget.style.display =
                                    "none";
                            }}

                        />

                    )}

                </div>


                {/* 예매 정보 */}
                <div className="home-card-info">

                    {/* 예매 시작 일시 */}
                    <span className="home-card-date">

                        {startDate ?? "-"}

                    </span>


                    {/* 아티스트명 */}
                    <strong>

                        {ticket.artistName || "-"}

                    </strong>


                    {/* 예매 유형 */}
                    <span>

                        {ticketType}

                    </span>

                </div>

            </>

        );


        // 공연 상세 화면 이동
        return ticket.concertId != null ? (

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

            {/* ========================================
                예매 유형 및 조건
                ======================================== */}

            <td>

                <div>
                    {ticketType}
                </div>

                {ticket.conditions && (

                    <div>
                        {ticket.conditions}
                    </div>

                )}

            </td>


            {/* ========================================
                예매 일시
                ======================================== */}

            <td>

                {/* 예매 시작 일시 */}
                <div>

                    {startDate ?? "시작일 미등록"}

                </div>


                {/* 예매 종료 일시 */}
                {endDate && (

                    <div>

                        ~ {endDate}

                    </div>

                )}

            </td>


            {/* ========================================
                예매처 및 티켓 가격
                ======================================== */}

            <td>

                {/* 외부 예매 페이지 이동 */}
                {bookingUrl ? (

                    <a

                        href={bookingUrl}

                        target="_blank"

                        rel="noopener noreferrer"

                        className="ticket-booking-link"

                    >

                        {ticket.platform ?? "예매처"}

                    </a>

                ) : (

                    <span>

                        {ticket.platform ?? "-"}

                    </span>

                )}


                {/* 해당 예매 일정의 좌석별 가격 */}
                {prices.length > 0 && (

                    <div className="ticket-prices">

                        {prices.map((item, index) => (

                            <div
                                key={`${item.seatType ?? "seat"}-${index}`}
                            >

                                {item.seatType && (
                                    `${item.seatType}: `
                                )}

                                {formatPrice(
                                    item.price,
                                    item.currency
                                )}

                            </div>

                        ))}

                    </div>

                )}

            </td>


            {/* ========================================
                예매 진행 상태
                ======================================== */}

            <td className="ticket-status">

                {status}

            </td>

        </tr>

    );
}
