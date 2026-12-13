import { useSearchParams } from "react-router-dom";
import { searchMockMusic } from "../../models/music/musicModel";

export function useSearchResultController() {

    // URL에서 검색 조건 받아오기
    const [searchParams] = useSearchParams();

    // 검색 대상
    const type = searchParams.get("type") ?? "artist";

    // 검색어
    const query = searchParams.get("query") ?? "";

    // Model에서 검색 결과 받아오기
    const results = searchMockMusic(type, query);

    // View에 전달
    return {
        type,
        query,
        results
    };
}