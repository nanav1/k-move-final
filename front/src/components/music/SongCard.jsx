import { Link } from "react-router-dom";
import { ChevronRight } from "lucide-react";

import MusicImage from "./MusicImage";

import "./MusicCard.css";


// 곡 공통 컴포넌트
export default function SongCard({
    song,
    track = false,
    detail = false
}) {

    // 곡 상세 화면 경로
    const path = `/songs/${song?.songId}`;

    // 재생 시간 변환 (밀리초 → 초)
    const totalSeconds = song?.durationMs == null
        ? null
        : Math.floor(song.durationMs / 1000);

    // 재생 시간 표시 (분:초)
    const duration = totalSeconds == null
        ? "-"
        : `${Math.floor(totalSeconds / 60)}:${String(totalSeconds % 60).padStart(2, "0")}`;


    // 곡 상세 모드 (SCR-005)
    if (detail) {
        return (
            <div className="song-detail-card">

                {/* 곡 대표 이미지 */}
                <MusicImage
                    type="recording"
                    mbid={song?.songId}
                    imageUrl={song?.imageUrl}
                    alt={song?.title ?? ""}
                    enabled={false}
                />

                {/* 곡 기본 정보 */}
                <div className="music-search-info">

                    {/* 곡명 */}
                    <h2>{song?.title ?? "-"}</h2>


                    {/* 아티스트명 */}
                    {song?.artistId ? (

                        <Link to={`/artists/${song.artistId}`}>
                            {song.artistName ?? "-"}
                        </Link>

                    ) : (

                        <span>{song?.artistName ?? "-"}</span>

                    )}


                    {/* 최초 발매일 */}
                    <span>
                        최초 발매일: {song?.releaseDate ?? "-"}
                    </span>


                    {/* 재생 시간 */}
                    <span>
                        재생 시간: {duration}
                    </span>

                </div>

            </div>
        );
    }


    // 곡 정보가 없는 경우
    if (!song) {
        return null;
    }


    // 수록곡 모드 (SCR-004)
    if (track) {

        const content = (
            <>
                <span>{song.trackNumber ?? "-"}</span>

                <strong>{song.title ?? "-"}</strong>

                <span>{duration}</span>
            </>
        );

        return song.songId ? (

            <Link to={path} className="album-track-row">
                {content}
            </Link>

        ) : (

            <div className="album-track-row">
                {content}
            </div>

        );
    }


    // 유효한 곡 ID가 없는 검색 결과 제외
    if (!song.songId) {
        return null;
    }


    // 검색 결과 모드 (SCR-002)
    return (
        <div className="music-search-row">

            <Link to={path} className="music-search-item">

                {/* 곡 대표 이미지 */}
                <MusicImage
                    type="recording"
                    mbid={song.songId}
                    imageUrl={song.imageUrl}
                    alt={song.title ?? ""}
                />

                {/* 곡 정보 */}
                <div className="music-search-info">

                    <strong>{song.title}</strong>

                    <span>{song.artistName ?? "-"}</span>

                </div>

                <ChevronRight />

            </Link>

        </div>
    );
}