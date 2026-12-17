import { useState, useEffect, useRef } from "react";

import { getMusicImage } from "../api/musicApi";


// 이미지 조회 결과 캐시
const imageCache = new Map();

// 진행 중인 이미지 요청
const pendingRequests = new Map();

// 이미지 캐시 유지 시간 (5시간)
const CACHE_TTL = 5 * 60 * 60 * 1000;

// 최대 캐시 개수
const MAX_CACHE_SIZE = 1000;

// 최대 동시 요청 수
const MAX_CONCURRENT_REQUESTS = 2;

let activeRequests = 0;

const requestQueue = [];


// 대기 중인 이미지 요청 실행
function processQueue() {

    while (
        activeRequests < MAX_CONCURRENT_REQUESTS &&
        requestQueue.length > 0
    ) {

        const task = requestQueue.shift();

        activeRequests++;

        task().finally(() => {

            activeRequests--;

            processQueue();
        });
    }
}


// 이미지 조회 요청 등록
function enqueueRequest(task) {

    return new Promise((resolve, reject) => {

        requestQueue.push(async () => {

            try {

                resolve(await task());

            } catch (error) {

                reject(error);
            }
        });

        processQueue();
    });
}


// 캐시 이미지 조회
function getCachedImage(key) {

    const cached = imageCache.get(key);

    if (!cached) return undefined;

    if (cached.expiresAt <= Date.now()) {

        imageCache.delete(key);

        return undefined;
    }

    return cached.imageUrl;
}


// 이미지 조회 결과 저장
function cacheImage(key, imageUrl) {

    if (imageCache.size >= MAX_CACHE_SIZE) {

        const firstKey =
            imageCache.keys().next().value;

        imageCache.delete(firstKey);
    }

    imageCache.set(key, {
        imageUrl,
        expiresAt: Date.now() + CACHE_TTL,
    });
}


// 이미지 조회 및 중복 요청 방지
function fetchImage(type, mbid) {

    const key = `${type}:${mbid}`;

    const cached = getCachedImage(key);

    // 이미지가 없는 것으로 확인된 결과도 재사용
    if (cached !== undefined) {

        return Promise.resolve(cached);
    }

    // 이미 조회 중이면 기존 요청 재사용
    if (pendingRequests.has(key)) {

        return pendingRequests.get(key);
    }

    const request = enqueueRequest(async () => {

        const response =
            await getMusicImage(type, mbid);

        if (!response?.success) {

            throw new Error(
                response?.message ||
                "이미지를 조회하지 못했습니다."
            );
        }

        const imageUrl =
            response.data?.imageUrl || null;

        cacheImage(key, imageUrl);

        return imageUrl;

    }).finally(() => {

        pendingRequests.delete(key);
    });

    pendingRequests.set(key, request);

    return request;
}


// 음악 이미지 지연 조회 Hook
export function useMusicImage({
    type,
    mbid,
    initialImageUrl,
    enabled = true,
}) {

    const imageRef = useRef(null);

    const [imageUrl, setImageUrl] =
        useState(initialImageUrl || null);

    const [loading, setLoading] =
        useState(false);


    useEffect(() => {

        let active = true;
        let observer = null;

        setImageUrl(initialImageUrl || null);
        setLoading(false);

        // 기존 이미지가 있으면 추가 조회하지 않음
        if (
            initialImageUrl ||
            !enabled ||
            !type ||
            !mbid
        ) {
            return;
        }

        const key = `${type}:${mbid}`;

        const cached = getCachedImage(key);

        if (cached !== undefined) {

            setImageUrl(cached);

            return;
        }


        // 이미지 조회
        async function loadImage() {

            if (!active) return;

            setLoading(true);

            try {

                const result =
                    await fetchImage(type, mbid);

                if (active) {

                    setImageUrl(result);
                }

            } catch {

                // 이미지 조회 실패 시 기본 아이콘 유지
                if (active) {

                    setImageUrl(null);
                }

            } finally {

                if (active) {

                    setLoading(false);
                }
            }
        }


        // 화면에 가까워진 이미지부터 조회
        if (
            imageRef.current &&
            typeof IntersectionObserver !== "undefined"
        ) {

            observer = new IntersectionObserver(
                (entries) => {

                    if (entries.some(
                        entry => entry.isIntersecting
                    )) {

                        observer.disconnect();

                        loadImage();
                    }
                },
                {
                    rootMargin: "100px",
                }
            );

            observer.observe(imageRef.current);

        } else {

            loadImage();
        }


        return () => {

            active = false;

            observer?.disconnect();
        };

    }, [
        type,
        mbid,
        initialImageUrl,
        enabled,
    ]);


    // 이미지 로딩 실패 처리
    function handleImageError() {

        setImageUrl(null);
    }


    return {
        imageRef,
        imageUrl,
        loading,
        handleImageError,
    };
}