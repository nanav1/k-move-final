import "./Music.css";
import { useSearchResultController } from "../../controllers/music/useSearchResultController";
import EmptyState from "../../components/EmptyState";
import ArtistCard from "../../components/music/ArtistCard";
import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";
import Loading from "../../components/Loading";


// SCR-002 음악 정보 검색 결과 화면
export default function SearchPage() {

    // Controller에서 데이터 받아오기
    const {
        type,
        query,
        results,
        loading,
        error,
        retry
    } = useSearchResultController();

    // 검색 대상별 제목
    const titles = {
        artist: "Artists",
        album: "Albums",
        song: "Songs"
    };

    return (
        <div className="music-search-page">

            {/* 검색 결과 제목 */}
            <h2>{query} 검색 결과</h2>

            <section className="music-search-section">

                <h3>{titles[type]}</h3>

                {/* 로딩 상태 */}
                {loading && (
                    <Loading message="검색 중입니다." />
                )}

                {/* 조회 오류 및 재시도 */}
                {!loading && error && (
                    <div className="music-search-error">

                        <p>{error}</p>

                        <button type="button" onClick={retry}>
                            다시 시도
                        </button>

                    </div>
                )}

                {/* 검색 결과가 없는 경우 */}
                {!loading && !error && results.length === 0 && (
                    <EmptyState message="검색 결과가 없습니다." />
                )}

                {/* 검색 결과 출력 */}
                {!loading && !error && results.map(item => {

                    // 아티스트
                    if (type === "artist") {
                        return (
                            <ArtistCard
                                key={item.artistId}
                                artist={item}
                            />
                        );

                    // 앨범
                    } else if (type === "album") {
                        return (
                            <AlbumCard
                                key={item.albumId}
                                album={item}
                            />
                        );

                    // 곡
                    } else if (type === "song") {
                        return (
                            <SongCard
                                key={item.songId}
                                song={item}
                            />
                        );
                    }

                    return null;
                })}

            </section>

        </div>
    );
}