
import { useEffect, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { CircleCheck, CircleAlert } from "lucide-react";
import { verifyEmail } from "../../api/memberApi";

import "./Auth.css";

// SCR-014 이메일 인증 처리 화면
export default function EmailVerificationPage() {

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


    return (
        <section className="auth-page">
            <div className="auth-card">

                {/* 인증 처리 중 */}
                {status === "loading" && (
                    <div className="auth-guide">

                        <h1>이메일 인증</h1>

                        <p>
                            이메일 인증을 처리하고 있습니다.
                        </p>

                    </div>
                )}

                {/* 인증 성공 */}
                {status === "success" && (
                    <div className="auth-guide">

                        <CircleCheck size={48} />

                        <h1>인증 완료</h1>

                        <p>회원가입이 완료되었습니다.</p>
                        <p>로그인 후 서비스를 이용해주세요.</p>

                    </div>
                )}

                {/* 인증 실패 */}
                {status === "error" && (
                    <div className="auth-guide">

                        <CircleAlert size={48} />

                        <h1>인증 실패</h1>

                        <p>{message}</p>

                        <p>
                            로그인 화면에서 인증 메일을
                            다시 요청할 수 있습니다.
                        </p>

                    </div>
                )}

                {/* 로그인 화면 이동 */}
                {status !== "loading" && (
                    <Link
                        to="/login"
                        className="auth-submit auth-link"
                    >
                        로그인 화면으로 이동
                    </Link>
                )}

            </div>
        </section>
    );
}
