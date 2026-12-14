import { Link } from "react-router-dom";
import { Music, ChevronRight } from "lucide-react";
import "./MusicCard.css";

// 곡 공통 컴포넌트
export default function SongCard({ song, track = false }) {
    // 곡 상세 화면 경로
    const path = `/songs/${song.songId}`;

    // 재생 시간 변환 (초 → 분:초)
    const duration = song.duration == null
        ? "-"
        : `${Math.floor(song.duration / 60)}:${String(song.duration % 60).padStart(2, "0")}`;



    // 수록곡 모드 (SCR-004)
    if (track) {
        return (
            <Link to={path} className="album-track-row">

                <span>{song.trackNumber}</span>

                <strong>{song.title}</strong>

                <span>{duration}</span>

            </Link>
        );
    }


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