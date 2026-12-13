import { Link } from "react-router-dom";
import { UserRound, ChevronRight } from "lucide-react";
import FavoriteButton from "./FavoriteButton";
import "./MusicCard.css";

// 아티스트 공통 컴포넌트
export default function ArtistCard({ artist, detail = false }) {

    // 프로필 이미지 공통 영역
    const profileImage = (
        <div className="music-search-image">
            {artist.imageUrl ? (
                <img src={artist.imageUrl} alt={artist.name} />
            ) : (
                <UserRound />
            )}
        </div>
    );

    // 상세 화면 모드 (SCR-003, 024, 025)
    if (detail) {
        return (
            <div className="artist-detail-card">

                {profileImage}

                <div className="music-search-info">

                    {/* 아티스트 이름 */}
                    <h2>{artist.name}</h2>

                    {/* 별칭 */}
                    {artist.aliases?.length > 0 && (
                        <span>{artist.aliases.join(" · ")}</span>
                    )}

                    {/* 국가 */}
                    {artist.country && (
                        <span>{artist.country}</span>
                    )}

                    {/* 활동 시작 연도 */}
                    {artist.startYear && (
                        <span>{artist.startYear}년 결성</span>
                    )}

                    {/* 즐겨찾기 */}
                    <FavoriteButton />

                </div>

            </div>
        );
    }

    // 검색 결과 모드 (SCR-002)
    return (
        <div className="music-search-row">

            <Link
                to={`/artists/${artist.artistId}`}
                className="music-search-item"
            >

                {profileImage}

                <div className="music-search-info">
                    <strong>{artist.name}</strong>
                </div>

                <ChevronRight />

            </Link>

            <FavoriteButton />

        </div>
    );
}