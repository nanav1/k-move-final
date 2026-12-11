import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { verifyEmail } from "../../api/memberApi";

export function useEmailVerificationController() {

    const [searchParams] = useSearchParams();
    const token = searchParams.get("token");

    // 인증 처리 결과
    const [result, setResult] = useState(null);

    // 중복 인증 요청 방지
    const requestRef = useRef(null);

    // 현재 인증 상태
    const status = !token
        ? "error"
        : result?.token === token
            ? result.status
            : "loading";

    // 현재 인증 메시지
    const message = !token
        ? "유효하지 않은 인증 링크입니다."
        : result?.token === token
            ? result.message
            : "";


    // 이메일 인증 요청
    useEffect(() => {

        if (!token) return;

        let active = true;

        // 동일한 토큰의 중복 요청 방지
        if (requestRef.current?.token !== token) {
            requestRef.current = {
                token,
                promise: verifyEmail(token)
            };
        }

        requestRef.current.promise
            .then(response => {

                if (!active) return;

                if (response.success) {

                    setResult({
                        token,
                        status: "success",
                        message: ""
                    });

                } else {

                    setResult({
                        token,
                        status: "error",
                        message:
                            response.message ||
                            "이메일 인증에 실패했습니다."
                    });
                }
            })
            .catch(err => {

                if (!active) return;

                setResult({
                    token,
                    status: "error",
                    message:
                        err.response?.data?.message ||
                        "이메일 인증에 실패했습니다."
                });
            });

        return () => {
            active = false;
        };

    }, [token]);


    // View에서 사용할 상태
    return {
        status,
        message
    };
}