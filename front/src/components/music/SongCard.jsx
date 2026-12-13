import { Link } from "react-router-dom";
import { Music, ChevronRight } from "lucide-react";
import "./MusicCard.css";

// 곡 공통 컴포넌트
export default function SongCard({ song }) {

    // 곡 상세 화면 경로
    const path = `/songs/${song.songId}`;

    return (
        <div className="music-search-row">

            <Link to={path} className="music-search-item">

                {/* 곡 기본 아이콘 */}
                <div className="music-search-image">
                    <Music />
                </div>

                {/* 곡 정보 */}
                <div className="music-search-info">
                    <strong>{song.title}</strong>
                    <span>{song.artistName}</span>
                </div>

                <ChevronRight />

            </Link>

        </div>
    );
}