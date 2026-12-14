import { Link } from "react-router-dom";
import "./MusicCard.css";


// 공연 상태
const statusLabels = {
    UPCOMING: "공연 예정",
    ONGOING: "공연 진행 중",
    ENDED: "공연 종료",
    CHANGED: "공연 변경",
    CANCELLED: "공연 취소"
};


// 공연 공통 컴포넌트
export default function ConcertCard({
    concert,
    detail = false
}) {

    // 공연 상세 화면 경로
    const path = `/concerts/${concert?.concertId}`;

    // 공연 일시
    const concertDate = concert?.concertDate
        ?.replace("T", " ").slice(0, 16) ?? "-";

    // 공연 상태
    const status =
        statusLabels[concert?.status] ?? "미확인";


    // 공연 대표 이미지
    const concertImage = (
        <div className="concert-card-image">

            {concert?.imageUrl && (
                <img
                    src={concert.imageUrl}
                    alt={concert.title}
                />
            )}

        </div>
    );


    // 공연 상세 모드 (SCR-007)
    if (detail) {
        return (
            <div className="concert-detail-card">

                {/* 왼쪽 공연 포스터 */}
                {concertImage}


                {/* 오른쪽 공연 정보 */}
                <div className="concert-detail-info">

                    {/* 공연명 및 상태 */}
                    <div className="concert-detail-header">

                        <h2>{concert?.title ?? "-"}</h2>

                        <span className="concert-status">
                            {status}
                        </span>

                    </div>


                    {/* 아티스트명 */}
                    {concert?.artistId ? (

                        <Link to={`/artists/${concert.artistId}`}>
                            {concert.artistName ?? "-"}
                        </Link>

                    ) : (

                        <span>{concert?.artistName ?? "-"}</span>

                    )}


                    {/* 공연 일시 */}
                    <span>{concertDate}</span>


                    {/* 공연 장소 */}
                    <span>{concert?.venue ?? "-"}</span>


                    {/* 티켓 가격 */}
                    <span>
                        티켓 가격: {concert?.price ?? "-"}
                    </span>

                </div>

            </div>
        );
    }


    // 유효한 공연 정보가 없는 경우
    if (!concert?.concertId) {
        return null;
    }


    // 공연 목록 모드 (SCR-003, 024)
    return (
        <Link to={path} className="concert-card">

            {concertImage}

            <div className="concert-card-info">

                <strong>{concert.title ?? "-"}</strong>

                <span>{concertDate}</span>

                <span>{concert.venue ?? "-"}</span>

            </div>

        </Link>
    );
}