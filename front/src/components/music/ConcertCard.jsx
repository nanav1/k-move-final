
import { Link } from "react-router-dom";
import "./MusicCard.css";


// ========================================
// 공연 상태 표시명
// ========================================

const statusLabels = {
    UPCOMING: "공연 예정",
    ONGOING: "공연 진행 중",
    ENDED: "공연 종료",
    POSTPONED: "공연 연기",
    CANCELED: "공연 취소",
    UNKNOWN: "미확인",

    // 기존 응답과의 호환성 유지
    CHANGED: "공연 변경",
    CANCELLED: "공연 취소"
};


// ========================================
// 공연 상세 화면 경로
// ========================================

function getConcertPath(concert) {

    if (!concert) return null;

    // setlist.fm 외부 공연
    if (concert.setlistId) {

        return `/concerts/external/${encodeURIComponent(
            concert.setlistId
        )}`;

    }

    // 자체 DB에 등록된 공연
    if (concert.concertId != null) {

        return `/concerts/${concert.concertId}`;

    }

    return null;
}


// ========================================
// 공연 일시 표시
// ========================================

function formatConcertDate(concert) {

    if (!concert) return "-";

    // 실제 공연 회차가 확인된 경우
    if (concert.concertDate) {

        const date =
            concert.concertDate.slice(0, 10);

        const time =
            concert.startTime?.slice(0, 5) ||
            concert.concertDate.slice(11, 16);

        return [date, time]
            .filter(Boolean)
            .join(" ");

    }

    // 공연 기간만 확인된 경우
    const startDate = concert.startDate;
    const endDate = concert.endDate;

    if (startDate && endDate) {

        return startDate === endDate
            ? startDate
            : `${startDate} ~ ${endDate}`;

    }

    if (startDate) {
        return `시작일: ${startDate}`;
    }

    if (endDate) {
        return `종료일: ${endDate}`;
    }

    return "-";
}


// 공연 공통 컴포넌트
export default function ConcertCard({

    concert,
    detail = false,
    home = false

}) {

    // 공연 상세 화면 경로
    const path = getConcertPath(concert);

    // 공연 일시
    const concertDate = formatConcertDate(concert);

    // 공연 상태
    const status =
        statusLabels[concert?.status] ?? "미확인";

    // 출연 아티스트 목록
    const artists = concert?.artists ?? [];


    // ========================================
    // 메인 화면 모드 (SCR-001)
    // ========================================

    if (home) {

        if (!concert) return null;

        const content = (

            <>

                {/* 아티스트 프로필 이미지 */}
                <div className="home-card-image">

                    {concert.artistImageUrl && (

                        <img
                            key={concert.artistImageUrl}
                            src={concert.artistImageUrl}
                            alt={concert.artistName ?? ""}
                            onError={e => {
                                e.currentTarget.style.display =
                                    "none";
                            }}
                        />

                    )}

                </div>


                {/* 공연 정보 */}
                <div className="home-card-info">

                    {/* 공연일 */}
                    <span className="home-card-date">

                        {concert.concertDate?.slice(0, 10) ?? "-"}

                    </span>


                    {/* 아티스트명 */}
                    <strong>

                        {concert.artistName || "-"}

                    </strong>


                    {/* 공연 장소 */}
                    <span>

                        {concert.venue ?? "-"}

                    </span>

                </div>

            </>

        );


        return path ? (

            <Link
                to={path}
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
    // 공연 대표 이미지
    // ========================================

    const concertImage = (

        <div className="concert-card-image">

            {concert?.imageUrl && (

                <img
                    key={concert.imageUrl}
                    src={concert.imageUrl}
                    alt={concert.title ?? ""}
                    onError={e => {
                        e.currentTarget.style.display =
                            "none";
                    }}
                />

            )}

        </div>

    );


    // ========================================
    // 공연 상세 모드 (SCR-007)
    // ========================================

    if (detail) {

        return (

            <div className="concert-detail-card">

                {/* 왼쪽 공연 포스터 */}
                {concertImage}


                {/* 오른쪽 공연 정보 */}
                <div className="concert-detail-info">

                    {/* 공연명 및 상태 */}
                    <div className="concert-detail-header">

                        <h2>

                            {concert?.title ?? "-"}

                        </h2>

                        <span className="concert-status">

                            {status}

                        </span>

                    </div>


                    {/* ========================================
                        출연 아티스트
                        ======================================== */}

                    {artists.length > 0 ? (

                        <span>

                            {artists.map((artist, index) => (

                                <span
                                    key={
                                        `${artist.artistId ??
                                            artist.name}-${index}`
                                    }
                                >

                                    {index > 0 && ", "}

                                    {/* MBID가 연결된 아티스트 */}
                                    {artist.artistId ? (

                                        <Link
                                            to={`/artists/${artist.artistId}`}
                                        >

                                            {artist.name ?? "-"}

                                        </Link>

                                    ) : (

                                        // MBID 미연결 아티스트
                                        <span>

                                            {artist.name ?? "-"}

                                        </span>

                                    )}

                                </span>

                            ))}

                        </span>

                    ) : concert?.artistId ? (

                        // 기존 데이터 형식 호환
                        <Link
                            to={`/artists/${concert.artistId}`}
                        >

                            {concert.artistName || "-"}

                        </Link>

                    ) : (

                        <span>

                            {concert?.artistName || "-"}

                        </span>

                    )}


                    {/* 공연 일시 또는 공연 기간 */}
                    <span>

                        {concertDate}

                    </span>


                    {/* 공연 장소 */}
                    <span>

                        {concert?.venue ?? "-"}

                    </span>


                    {/* 티켓 가격 */}
                    <span>

                        티켓 가격: {concert?.price ?? "-"}

                    </span>

                </div>

            </div>

        );

    }


    // ========================================
    // 공연 목록 모드 (SCR-003, SCR-024)
    // ========================================

    if (!concert) return null;


    const content = (

        <>

            {/* 공연 대표 이미지 */}
            {concertImage}


            {/* 공연 기본 정보 */}
            <div className="concert-card-info">

                {/* 공연명 */}
                <strong>

                    {concert.title ?? "-"}

                </strong>


                {/* 공연 일시 */}
                <span>

                    {concertDate}

                </span>


                {/* 공연 장소 */}
                <span>

                    {concert.venue ?? "-"}

                </span>

            </div>

        </>

    );


    // 국내 및 외부 공연 상세 화면 이동
    return path ? (

        <Link
            to={path}
            className="concert-card"
        >

            {content}

        </Link>

    ) : (

        // 식별자가 없는 공연은 정보만 표시
        <div className="concert-card">

            {content}

        </div>

    );

}
