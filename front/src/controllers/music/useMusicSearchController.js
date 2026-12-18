import { useState, useEffect } from "react";
import { useNavigate, useLocation } from "react-router-dom";

export function useMusicSearchController() {

    const navigate = useNavigate();
    const location = useLocation();

    // 검색 대상
    const [type, setType] = useState("artist");

    // 검색어
    const [query, setQuery] = useState("");


    // 페이지 이동 시 검색 상태 초기화
    useEffect(() => {

        if (location.pathname === "/search") {

            const params = new URLSearchParams(
                location.search
            );

            setType(params.get("type") || "artist");
            setQuery(params.get("query") || "");

        } else {

            setType("artist");
            setQuery("");
        }

    }, [location.pathname, location.search]);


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