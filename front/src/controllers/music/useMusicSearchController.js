import { useState, useEffect } from "react";
import { useNavigate, useLocation } from "react-router-dom";

export function useMusicSearchController() {

    const navigate = useNavigate();
    const location = useLocation();

    // 검색 대상
    const [type, setType] = useState("artist");

    // 검색어
    const [query, setQuery] = useState("");


    // 검색 결과 페이지를 벗어나면 검색어 초기화
    useEffect(() => {

        if (location.pathname !== "/search") {
            setQuery("");
        }

    }, [location.pathname]);


    // 검색
    function handleSearch(e) {

        e.preventDefault();

        if (!query.trim()) return;

        const params = new URLSearchParams({
            type: type,
            query: query.trim()
        });

        navigate(`/search?${params.toString()}`);
    }


    return {
        type,
        setType,
        query,
        setQuery,
        handleSearch
    };
}