import { Link } from "react-router-dom";
import { Disc3, ChevronRight } from "lucide-react";
import "./MusicCard.css";

// 앨범 공통 컴포넌트
export default function AlbumCard({
    album,
    grid = false,
    detail = false,
    trackCount = null
}) {

    // 발매 연도
    const year = album?.releaseDate?.slice(0, 4);

    // 앨범 상세 화면 경로
    const path = `/albums/${album?.albumId}`;

    // 앨범 커버 이미지
    const coverImage = (
        <div className="music-search-image">

            {album?.imageUrl ? (
                <img
                    src={album.imageUrl}
                    alt={album.title}
                />
            ) : (
                !grid && <Disc3 />
            )}

        </div>
    );


    // 앨범 상세 모드 (SCR-004)
    if (detail) {
        return (
            <div className="album-detail-card">

                {coverImage}

                <div className="music-search-info">

                    {/* 앨범명 */}
                    <h2>{album?.title ?? "-"}</h2>

                    {/* 아티스트명 */}
                    {album?.artistId ? (
                        <Link to={`/artists/${album.artistId}`}>
                            {album.artistName ?? "-"}
                        </Link>
                    ) : (
                        <span>{album?.artistName ?? "-"}</span>
                    )}

                    {/* 앨범 기본 정보 */}
                    <span>
                        발매일: {album?.releaseDate ?? "-"}
                    </span>

                    <span>
                        유형: {album?.type ?? "-"}
                    </span>

                    <span>
                        수록곡: {
                            album && trackCount != null
                                ? `${trackCount}곡`
                                : "-"
                        }
                    </span>

                </div>

            </div>
        );
    }


    // 유효한 앨범 정보가 없는 경우
    if (!album?.albumId) {
        return null;
    }


    // 앨범 목록 모드 (SCR-003, 025)
    if (grid) {
        return (
            <Link to={path} className="album-grid-card">

                {coverImage}

                <div className="music-search-info">

                    <strong>{album.title}</strong>

                    <span>
                        {year ?? "-"} · {album.type ?? "-"}
                    </span>

                </div>

            </Link>
        );
    }


    // 검색 결과 모드 (SCR-002)
    return (
        <div className="music-search-row">

            <Link to={path} className="music-search-item">

                {coverImage}

                <div className="music-search-info">

                    <strong>{album.title}</strong>

                    <span>
                        {album.artistName ?? "-"} · {year ?? "-"}
                    </span>

                </div>

                <ChevronRight />

            </Link>

        </div>
    );
}