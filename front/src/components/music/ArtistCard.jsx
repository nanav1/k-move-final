import { Link } from "react-router-dom";
import { ChevronRight, Heart } from "lucide-react";

import FavoriteButton from "./FavoriteButton";
import MusicImage from "./MusicImage";

import "./MusicCard.css";


// 아티스트 공통 컴포넌트
export default function ArtistCard({ artist, detail = false }) {

    // 프로필 이미지 공통 영역
    const profileImage = (
        <MusicImage
            type="artist"
            mbid={artist?.artistId}
            imageUrl={artist?.imageUrl}
            alt={artist?.name ?? ""}
            enabled={!detail}
        />
    );


    // ========================================
    // 상세 화면 모드 (SCR-003)
    // ========================================

    if (detail) {
        return (
            <div className="artist-detail-card">

                {profileImage}

                <div className="music-search-info">

                    {/* 아티스트 이름 */}
                    <h2>{artist?.name ?? "-"}</h2>


                    {/* 별칭 */}
                    {artist?.aliases?.length > 0 && (
                        <span>
                            {artist.aliases.join(" · ")}
                        </span>
                    )}


                    {/* 국가 */}
                    {artist?.country && (
                        <span>{artist.country}</span>
                    )}


                    {/* 활동 시작 연도 */}
                    {artist?.startYear && (
                        <span>{artist.startYear}년 결성</span>
                    )}


                    {/* 즐겨찾기 */}
                    {artist?.artistId ? (

                        <FavoriteButton
                            artistId={artist.artistId}
                            isFavorite={artist.isFavorite}
                        />

                    ) : (

                        <button
                            type="button"
                            className="music-favorite-button"
                            aria-label="즐겨찾기"
                            disabled
                        >
                            <Heart />
                        </button>

                    )}

                </div>

            </div>
        );
    }


    // 검색 결과에 유효한 아티스트가 없는 경우
    if (!artist?.artistId) {
        return null;
    }


    // ========================================
    // 검색 결과 모드 (SCR-002)
    // ========================================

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


            {/* 즐겨찾기 */}
            <FavoriteButton
                artistId={artist.artistId}
                isFavorite={artist.isFavorite}
            />

        </div>
    );
}