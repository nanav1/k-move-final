import { Link } from "react-router-dom";
import "./MusicCard.css";

// 공연 공통 컴포넌트
export default function ConcertCard({ concert }) {

    // 공연 상세 화면 경로
    const path = `/concerts/${concert.concertId}`;

    return (
        <Link to={path} className="concert-card">

            {/* 공연 대표 이미지 */}
            <div className="concert-card-image">
                {concert.imageUrl && (
                    <img
                        src={concert.imageUrl}
                        alt={concert.title}
                    />
                )}
            </div>

            {/* 공연 정보 */}
            <div className="concert-card-info">

                <strong>{concert.title}</strong>

                <span>
                    {concert.concertDate.replace("T", " ").slice(0, 16)}
                </span>

                <span>{concert.venue}</span>

            </div>

        </Link>
    );
}