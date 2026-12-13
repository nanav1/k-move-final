import "./Music.css";
import { Link } from "react-router-dom";
import { Music, ChevronRight } from "lucide-react";
import { useSearchResultController } from "../../controllers/music/useSearchResultController";
import EmptyState from "../../components/EmptyState";
import ArtistCard from "../../components/music/ArtistCard";
import AlbumCard from "../../components/music/AlbumCard";

// SCR-002 음악 정보 검색 결과 화면
export default function SearchPage() {

    // Controller에서 데이터 받아오기
    const { type, query, results } = useSearchResultController();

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

                {/* 검색 결과가 없는 경우 */}
                {results.length === 0 && (
                    <EmptyState message="검색 결과가 없습니다." />
                )}

                {/* 검색 결과 출력 */}
                {results.map(item => {

                    let path;
                    let name;
                    let description;
                    let id;

                    // 아티스트
                    if (type === "artist") {

                        return <ArtistCard key={item.artistId} artist={item} />;

                    // 앨범
                    } else if (type === "album") {

                        return <AlbumCard key={item.albumId} album={item} />;
                    // 곡
                    } else if (type === "song") {

                        id = item.songId;
                        path = `/songs/${id}`;
                        name = item.title;
                        description = item.artistName;

                    // 지원하지 않는 검색 대상
                    } else {
                        return null;
                    }

                    return (
                        <div key={id} className="music-search-row">

                            {/* 상세 화면 이동 */}
                            <Link to={path} className="music-search-item">

                                {/* 곡 기본 아이콘 */}
                                <div className="music-search-image">
                                    <Music />
                                </div>

                                {/* 음악 정보 */}
                                <div className="music-search-info">
                                    <strong>{name}</strong>
                                    <span>{description}</span>
                                </div>

                                <ChevronRight />

                            </Link>

                            
                        </div>
                    );
                })}

            </section>

        </div>
    );
}