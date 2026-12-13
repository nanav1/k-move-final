import { Link } from "react-router-dom";
import { UserRound, ChevronRight } from "lucide-react";
import FavoriteButton from "./FavoriteButton";

// 아티스트 공통 컴포넌트
export default function ArtistCard({ artist }) {

    return (
        <div className="music-search-row">

            {/* 아티스트 상세 화면 이동 */}
            <Link
                to={`/artists/${artist.artistId}`}
                className="music-search-item"
            >

                {/* 프로필 이미지 */}
                <div className="music-search-image">
                    {artist.imageUrl ? (
                        <img src={artist.imageUrl} alt={artist.name} />
                    ) : (
                        <UserRound />
                    )}
                </div>

                {/* 아티스트 이름 */}
                <div className="music-search-info">
                    <strong>{artist.name}</strong>
                </div>

                <ChevronRight />

            </Link>

            {/* 즐겨찾기 공통 컴포넌트 */}
            <FavoriteButton />

        </div>
    );
}