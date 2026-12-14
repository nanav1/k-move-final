import { useParams } from "react-router-dom";

import {
    getMockArtist,
    getMockArtistAlbums,
    getMockUpcomingConcerts,
    getMockPastConcerts
} from "../../models/music/musicDetailModel";

// SCR-003 아티스트 상세 화면 Controller
export function useArtistDetailController() {

    // URL에서 아티스트 ID 가져오기
    const { artistId } = useParams();

    // 아티스트 기본 정보 조회
    const artist = getMockArtist(artistId);

    // 다가오는 공연 최대 3건
    const upcomingConcerts =
        getMockUpcomingConcerts(artistId).slice(0, 3);

    // 지난 공연 최대 3건
    const pastConcerts =
        getMockPastConcerts(artistId).slice(0, 3);

    // 최근 발매 앨범 최대 3건
    const recentAlbums =
        getMockArtistAlbums(artistId).slice(0, 3);

    // View에 데이터 전달
    return {
        artist,
        upcomingConcerts,
        pastConcerts,
        recentAlbums
    };
}