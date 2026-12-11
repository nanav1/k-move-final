import { Link } from "react-router-dom";
import { CircleCheck, CircleAlert } from "lucide-react";
import { useEmailVerificationController } from "../../controllers/auth/useEmailVerificationController";

import "./Auth.css";

// SCR-014 이메일 인증 처리 화면
export default function EmailVerificationPage() {

    const {
        status,
        message
    } = useEmailVerificationController();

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
