
import "./Music.css";
import { Link, useParams } from "react-router-dom";
import { useArtistAlbumsController } from "../../controllers/music/useArtistAlbumsController";

import AlbumCard from "../../components/music/AlbumCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";

import BackLink from "../../components/BackLink";

// ========================================
// 앨범 유형
// ========================================

const albumTypes = [
    { value: "all", label: "전체" },
    { value: "Album", label: "Album" },
    { value: "Single", label: "Single" },
    { value: "EP", label: "EP" }
];


// SCR-025 아티스트별 앨범 목록 화면
export default function ArtistAlbumsPage() {

    const { artistId } = useParams();

    const {

        // 아티스트 정보
        artist,

        // 앨범 목록
        albums,

        // 앨범 유형
        type,
        changeType,

        // 더보기
        hasMore,
        loadMore,

        // 조회 상태
        loading,
        error,

        // 재시도
        retry

    } = useArtistAlbumsController();


    // ========================================
    // 아티스트 기본 정보
    // ========================================

    const artistProfile = (

        <>

            <div className="music-search-image">

                {artist?.imageUrl && (

                    <img

                        src={artist.imageUrl}

                        alt={artist.name}

                    />

                )}

            </div>

            <h2>
                {artist?.name ?? "-"}
            </h2>

        </>

    );


    return (

        <div className="artist-albums-page">

            <BackLink to={`/artists/${artistId}`}>
                아티스트 상세
            </BackLink>

            {/* ========================================
                1. 아티스트 기본 정보
                항상 표시
                ======================================== */}

            {artist?.artistId ? (

                <Link

                    to={`/artists/${artist.artistId}`}

                    className="artist-albums-profile"

                >

                    {artistProfile}

                </Link>

            ) : (

                <div className="artist-albums-profile">

                    {artistProfile}

                </div>

            )}


            {/* ========================================
                2. 앨범 목록 제목
                항상 표시
                ======================================== */}

            <h3>앨범 목록</h3>


            {/* ========================================
                3. 앨범 유형 필터
                항상 표시
                ======================================== */}

            <div className="album-type-tabs">

                {albumTypes.map(item => (

                    <button

                        key={item.value}

                        type="button"

                        className={
                            type === item.value
                                ? "active"
                                : ""
                        }

                        aria-pressed={
                            type === item.value
                        }

                        onClick={() =>
                            changeType(item.value)
                        }

                    >

                        {item.label}

                    </button>

                ))}

            </div>


            {/* ========================================
                4. 앨범 목록
                조회 상태에 따라 내부 내용 변경
                ======================================== */}

            <div className="artist-albums-grid">

                {/* 정상 조회된 앨범 목록 */}
                {albums.map(album => (

                    <AlbumCard

                        key={album.albumId}

                        album={album}

                        grid={true}

                    />

                ))}

            </div>


            {/* 앨범 조회 상태 */}
            {loading ? (

                <Loading
                    message="앨범 정보를 조회 중입니다."
                />

            ) : error ? (

                <ErrorMessage

                    message={error}

                    onRetry={retry}

                />

            ) : !artist ? (

                <EmptyState
                    message="아티스트 정보를 불러올 수 없습니다."
                />

            ) : albums.length === 0 ? (

                <EmptyState
                    message="앨범 정보가 없습니다."
                />

            ) : null}


            {/* ========================================
                5. 앨범 목록 더보기
                항상 표시
                ======================================== */}

            <div className="album-load-more">

                <button

                    type="button"

                    onClick={loadMore}

                    disabled={
                        loading ||
                        !!error ||
                        !hasMore
                    }

                >

                    {loading
                        ? "조회 중..."
                        : "더보기"}

                </button>

            </div>

        </div>

    );
}
