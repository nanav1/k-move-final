import { useState } from "react";
import { useNavigate } from "react-router-dom";

export function useMusicSearchController() {

    const navigate = useNavigate();

    // 검색 대상
    const [type, setType] = useState("artist");

    // 검색어
    const [query, setQuery] = useState("");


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