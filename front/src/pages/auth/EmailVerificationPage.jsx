import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { CircleCheck, CircleAlert } from "lucide-react";
import { verifyEmail } from "../../api/memberApi";

import { useAuth } from "../../contexts/auth";
import "./Auth.css";

// SCR-014 이메일 인증 처리 화면
export default function EmailVerificationPage() {

    const { hash } = useLocation();
    const { setUser, loading } = useAuth();
    const token = new URLSearchParams(hash.slice(1)).get("token");
    const [result, setResult] = useState(null);
    const status = !token ? "error" : result?.token === token ? result.status : "ready";
    const message = token ? result?.message : "유효하지 않은 인증 링크입니다.";

    async function confirmVerification() {
        setResult({ token, status: "loading" });

        try {
            const response = await verifyEmail(token);
            setUser(response.data);
            setResult({ token, status: "success" });
        } catch (err) {
            setResult({
                token,
                status: "error",
                message: err.response?.data?.message || "이메일 인증에 실패했습니다."
            });
        }
    }

    return (
        <section className="auth-page">
            <div className="auth-card">

                {status === "ready" && (
                    <div className="auth-guide">
                        <h1>이메일 인증</h1>
                        <p>가입을 요청한 브라우저에서 이메일 인증을 완료해 주세요.</p>
                        <button type="button" className="auth-submit" onClick={confirmVerification} disabled={loading}>
                            이메일 인증 완료
                        </button>
                    </div>
                )}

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
                        <p>로그인되었습니다.</p>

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
                {(status === "success" || status === "error") && (
                    <Link
                        to={status === "success" ? "/" : "/login"}
                        className="auth-submit auth-link"
                    >
                        {status === "success" ? "홈으로 이동" : "로그인 화면으로 이동"}
                    </Link>
                )}

            </div>
        </section>
    );
}
