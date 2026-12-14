import "./Music.css";
import { Link } from "react-router-dom";
import { useArtistAlbumsController } from "../../controllers/music/useArtistAlbumsController";

import AlbumCard from "../../components/music/AlbumCard";
import EmptyState from "../../components/EmptyState";

// 앨범 유형
const albumTypes = [
    { value: "all", label: "전체" },
    { value: "Album", label: "Album" },
    { value: "Single", label: "Single" },
    { value: "EP", label: "EP" }
];

// SCR-025 아티스트별 앨범 목록 화면
export default function ArtistAlbumsPage() {

    const {
        artist,
        albums,
        type,
        changeType,
        hasMore,
        loadMore,
        loading,
        error,
        retry
    } = useArtistAlbumsController();

    if (loading) {
        return <EmptyState message="앨범 목록을 조회 중입니다." />;
    }

    if (error) {
        return (
            <div className="music-search-error">
                <p>{error}</p>
                <button type="button" onClick={retry}>
                    다시 시도
                </button>
            </div>
        );
    }

    if (!artist) {
        return <EmptyState message="아티스트 정보가 없습니다." />;
    }

    return (
        <div className="artist-albums-page">

            {/* 아티스트 정보 */}
            <Link
                to={`/artists/${artist.artistId}`}
                className="artist-albums-profile"
            >
                <div className="music-search-image">
                    {artist.imageUrl && (
                        <img
                            src={artist.imageUrl}
                            alt={artist.name}
                        />
                    )}
                </div>

                <h2>{artist.name}</h2>

            </Link>

            {/* 앨범 목록 제목 */}
            <h3>앨범 목록</h3>

            {/* 앨범 유형 필터 */}
            <div className="album-type-tabs">

                {albumTypes.map(item => (
                    <button
                        key={item.value}
                        type="button"
                        className={
                            type === item.value ? "active" : ""
                        }
                        onClick={() => changeType(item.value)}
                    >
                        {item.label}
                    </button>
                ))}

            </div>

            {/* 앨범 목록 */}
            {albums.length === 0 && (
                <EmptyState message="앨범 정보가 없습니다." />
            )}

            <div className="artist-albums-grid">

                {albums.map(album => (
                    <AlbumCard
                        key={album.albumId}
                        album={album}
                        grid={true}
                    />
                ))}

            </div>

            {/* 더보기 */}
            {hasMore && (
                <div className="album-load-more">

                    <button type="button" onClick={loadMore}>
                        더보기
                    </button>

                </div>
            )}

        </div>
    );
}