import "./Music.css";
import { Link, useLocation } from "react-router-dom";
import { Music, UserRound, Disc3, ChevronRight, Heart } from "lucide-react";
import { useSearchResultController } from "../../controllers/music/useSearchResultController";
import { useAuth } from "../../contexts/AuthContext";
import EmptyState from "../../components/EmptyState";


// SCR-002 음악 정보 검색 결과 화면
export default function SearchPage() {

    // 회원 로그인 상태 확인
    const { isLoggedIn } = useAuth();

    // 현재 화면 위치
    const location = useLocation();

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

                        id = item.artistId;
                        path = `/artists/${id}`;
                        name = item.name;

                    // 앨범
                    } else if (type === "album") {

                        id = item.albumId;
                        path = `/albums/${id}`;
                        name = item.title;
                        description = `${item.artistName} · ${item.releaseDate?.slice(0, 4) ?? ""}`;

                    // 곡
                    } else if (type === "song") {

                        id = item.songId;
                        path = `/songs/${id}`;
                        name = item.title;
                        description = item.artistName;
                    }

                    return (
                        <div key={id} className="music-search-row">

                            {/* 상세 화면 이동 */}
                            <Link to={path} className="music-search-item">

                                {/* 이미지 및 기본 아이콘 */}
                                <div className="music-search-image">
                                    {type !== "song" && item.imageUrl ? (
                                        <img src={item.imageUrl} alt={name} />
                                    ) : (
                                        <>
                                            {type === "artist" && <UserRound />}
                                            {type === "album" && <Disc3 />}
                                            {type === "song" && <Music />}
                                        </>
                                    )}
                                </div>

                                {/* 음악 정보 */}
                                <div className="music-search-info">
                                    <strong>{name}</strong>
                                    <span>{description}</span>
                                </div>

                                <ChevronRight />

                            </Link>

                            {/* 아티스트 즐겨찾기 */}
                            {type === "artist" && (
                                isLoggedIn ? (
                                    <button
                                        type="button"
                                        className="music-favorite-button"
                                        aria-label="즐겨찾기"
                                        disabled
                                    >
                                        <Heart />
                                    </button>
                                ) : (
                                    <Link
                                        to="/login"
                                        state={{ from: location }}
                                        className="music-favorite-button"
                                        aria-label="로그인 후 즐겨찾기"
                                    >
                                        <Heart />
                                    </Link>
                                )
                            )}

                        </div>
                    );
                })}

            </section>

        </div>
    );
}