import { Link } from "react-router-dom";
import { ChevronRight, Heart } from "lucide-react";

import FavoriteButton from "./FavoriteButton";
import MusicImage from "./MusicImage";

import "./MusicCard.css";


// 아티스트 공통 컴포넌트
export default function ArtistCard({ artist, detail = false }) {

    // 상세 화면 표시용 별칭 정리
    const aliases = [...new Set(
        (artist?.aliases ?? [])
            .map(alias => alias.trim())
            .filter(alias =>
                alias &&
                alias.toLowerCase() !==
                    artist?.name?.toLowerCase()
            )
            // 한글, 일본어, 라틴 문자 및 일반 기호만 허용
            .filter(alias =>
                /^[\p{Script=Latin}\p{Script=Hangul}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Han}\p{N}\p{P}\p{M}\s]+$/u.test(alias)
            )
    )].slice(0, 5);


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
                    {aliases.length > 0 && (
                        <span
                            className="artist-detail-aliases"
                            title={aliases.join(" · ")}
                        >
                            {aliases.join(" · ")}
                        </span>
                    )}


                    {/* 국가 및 연도 */}
                    {(artist?.country || artist?.startYear) && (
                        <span>
                            {[artist.country, artist.startYear]
                                .filter(Boolean)
                                .join(" · ")}
                        </span>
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