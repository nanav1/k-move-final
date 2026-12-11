
import { Link, useNavigate, useLocation } from "react-router-dom";
import { useState } from "react";
import { useAuth } from "../../contexts/auth";
import { resendVerification } from "../../api/memberApi";

import "./Auth.css";

// SCR-015 로그인 화면
export default function LoginPage() {

    const navigate = useNavigate();
    const location = useLocation();
    const { login, loading: authLoading } = useAuth();

    // 로그인 정보
    const [form, setForm] = useState({
        email: "",
        password: ""
    });

    // 로그인 요청 상태
    const [loading, setLoading] = useState(false);

    // 입력 오류
    const [error, setError] = useState({});

    // 서버 응답 메시지
    const [message, setMessage] = useState("");

    // 이메일 미인증 계정
    const [unverifiedEmail, setUnverifiedEmail] = useState("");

    // 인증 메일 재발송 상태
    const [resending, setResending] = useState(false);
    const [resendMessage, setResendMessage] = useState("");

    // 로그인 성공 후 이동 경로
    const from = location.state?.from;

    const redirectPath = from
        ? from.pathname + from.search + from.hash
        : "/";


    // 값 변경 감지
    function handleChange(e) {

        const { name, value } = e.target;

        setForm(prev => ({
            ...prev,
            [name]: value
        }));

        setError(prev => ({
            ...prev,
            [name]: ""
        }));

        setMessage("");
        setUnverifiedEmail("");
        setResendMessage("");
    }


    // 유효성 검증
    function validate() {

        const nextErrors = {};

        // 이메일 형식
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
            nextErrors.email = "올바른 이메일 주소를 입력해주세요.";
        }

        // 비밀번호 입력 여부
        if (!form.password) {
            nextErrors.password = "비밀번호를 입력해주세요.";
        }

        setError(nextErrors);

        return Object.keys(nextErrors).length === 0;
    }


    // 로그인 API 오류 처리
    function handleLoginError(data, email, status) {

        if (status === 403 && data?.message === "이메일 인증이 필요합니다.") {
            setUnverifiedEmail(email);
        } else {
            setMessage(
                data?.message ||
                "로그인에 실패했습니다."
            );
        }
    }


    // 로그인 요청
    async function handleSubmit(e) {

        e.preventDefault();

        if (loading || authLoading || resending || !validate()) return;

        setLoading(true);
        setMessage("");
        setUnverifiedEmail("");
        setResendMessage("");

        const email = form.email.trim();

        try {
            const response = await login({
                email,
                password: form.password
            });

            if (response.success) {
                navigate(redirectPath, { replace: true });
            } else {
                handleLoginError(response, email);
            }

        } catch (err) {
            handleLoginError(err.response?.data, email, err.response?.status);

        } finally {
            setLoading(false);
        }
    }


    // 인증 메일 재발송
    async function handleResend() {

        if (!unverifiedEmail || resending || loading) return;

        setResending(true);
        setResendMessage("");

        try {
            const response = await resendVerification(
                unverifiedEmail, form.password
            );

            setResendMessage(
                response.success
                    ? "인증 메일을 다시 발송했습니다."
                    : response.message || "재발송에 실패했습니다."
            );

        } catch (err) {
            setResendMessage(
                err.response?.data?.message ||
                "인증 메일 재발송에 실패했습니다."
            );

        } finally {
            setResending(false);
        }
    }


    return (
        <section className="auth-page">
            <div className="auth-card">

                <h1>로그인</h1>

                <form
                    className="auth-form"
                    onSubmit={handleSubmit}
                    noValidate
                >

                    {/* 이메일 */}
                    <div className="auth-field">

                        <label htmlFor="email">이메일</label>

                        <input
                            id="email"
                            name="email"
                            type="email"
                            placeholder="이메일 주소 입력"
                            autoComplete="email"
                            value={form.email}
                            onChange={handleChange}
                            disabled={loading || resending}
                            className={error.email ? "input-error" : ""}
                        />

                        {error.email && (
                            <span className="auth-error" role="alert">
                                {error.email}
                            </span>
                        )}

                    </div>

                    {/* 비밀번호 */}
                    <div className="auth-field">

                        <label htmlFor="password">비밀번호</label>

                        <input
                            id="password"
                            name="password"
                            type="password"
                            placeholder="비밀번호 입력"
                            autoComplete="current-password"
                            value={form.password}
                            onChange={handleChange}
                            disabled={loading || resending}
                            className={error.password ? "input-error" : ""}
                        />

                        {error.password && (
                            <span className="auth-error" role="alert">
                                {error.password}
                            </span>
                        )}

                    </div>

                    {/* 서버 오류 메시지 */}
                    {message && (
                        <span className="auth-error" role="alert">
                            {message}
                        </span>
                    )}

                    {/* 로그인 버튼 */}
                    <button
                        type="submit"
                        className="auth-submit"
                        disabled={loading || authLoading || resending}
                    >
                        {loading ? "로그인 중..." : "로그인"}
                    </button>

                    {/* 이메일 미인증 안내 */}
                    {unverifiedEmail && (

                        <div className="auth-verification-notice">

                            <strong>이메일 인증이 필요합니다.</strong>

                            <p>
                                {unverifiedEmail}의 인증을 완료해주세요.
                            </p>

                            <button
                                type="button"
                                className="auth-resend-button"
                                onClick={handleResend}
                                disabled={resending || loading}
                            >
                                {resending
                                    ? "발송 중..."
                                    : "인증 메일 재발송"}
                            </button>

                            {resendMessage && (
                                <p role="status">
                                    {resendMessage}
                                </p>
                            )}

                        </div>
                    )}

                </form>

                {/* 회원가입 이동 */}
                <div className="auth-footer">
                    아직 계정이 없으신가요?
                    <Link to="/signup">회원가입</Link>
                </div>

            </div>
        </section>
    );
}
