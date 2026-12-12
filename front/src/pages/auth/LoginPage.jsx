import { Link, useLocation } from "react-router-dom";
import { useLoginController } from "../../controllers/auth/useLoginController";

import "./Auth.css";

// SCR-015 로그인 화면
export default function LoginPage() {

    const location = useLocation();

    const {
        form,
        loading,
        authLoading,
        error,
        message,
        handleChange,
        handleSubmit
    } = useLoginController();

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
                            disabled={loading}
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
                            disabled={loading}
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
                        disabled={loading || authLoading}
                    >
                        {loading ? "로그인 중..." : "로그인"}
                    </button>

                </form>

                {/* 회원가입 이동 */}
                <div className="auth-footer">
                    아직 계정이 없으신가요?

                    <Link
                        to="/signup"
                        state={{ from: location.state?.from }}
                    >
                        회원가입
                    </Link>
                </div>

            </div>
        </section>
    );
}