import { Link } from "react-router-dom";
import { MailCheck } from "lucide-react";
import { useSignupController } from "../../controllers/auth/useSignupController";

import "./Auth.css";

// SCR-014 회원가입 화면
export default function SignupPage() {

    const {
        form,
        step,
        loading,
        message,
        error,
        handleChange,
        handleSubmit,
        handleResend
    } = useSignupController();

    // 이메일 인증 대기 화면
    if (step === "pending") {

        return (
            <section className="auth-page">
                <div className="auth-card">

                    <h1>이메일 인증</h1>

                    <div className="auth-guide">

                        <MailCheck size={48} />

                        <strong>{form.email}</strong>

                        <p>
                            인증 메일을 발송했습니다.
                        </p>

                        <p>
                            이메일에 포함된 인증 링크를 눌러
                            회원가입을 완료해주세요.
                        </p>

                    </div>

                    {/* 재발송 결과 */}
                    {message && (
                        <p className="auth-message" role="status">
                            {message}
                        </p>
                    )}

                    {/* 인증 메일 재발송 */}
                    <button
                        type="button"
                        className="auth-submit"
                        onClick={handleResend}
                        disabled={loading}
                    >
                        {loading
                            ? "처리 중..."
                            : "인증 메일 재발송"}
                    </button>

                    <div className="auth-footer">
                        <Link to="/login">
                            로그인 화면으로 이동
                        </Link>
                    </div>

                </div>
            </section>
        );
    }


    // 회원 정보 입력 화면
    return (
        <section className="auth-page">
            <div className="auth-card">

                <h1>회원가입</h1>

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

                    {/* 닉네임 */}
                    <div className="auth-field">

                        <label htmlFor="nickname">닉네임</label>

                        <input
                            id="nickname"
                            name="nickname"
                            type="text"
                            placeholder="2~20자"
                            autoComplete="nickname"
                            value={form.nickname}
                            onChange={handleChange}
                            disabled={loading}
                            className={error.nickname ? "input-error" : ""}
                        />

                        {error.nickname && (
                            <span className="auth-error" role="alert">
                                {error.nickname}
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
                            placeholder="8자 이상"
                            autoComplete="new-password"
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

                    {/* 비밀번호 확인 */}
                    <div className="auth-field">

                        <label htmlFor="passwordConfirm">
                            비밀번호 확인
                        </label>

                        <input
                            id="passwordConfirm"
                            name="passwordConfirm"
                            type="password"
                            placeholder="비밀번호 다시 입력"
                            autoComplete="new-password"
                            value={form.passwordConfirm}
                            onChange={handleChange}
                            disabled={loading}
                            className={
                                error.passwordConfirm
                                    ? "input-error"
                                    : ""
                            }
                        />

                        {error.passwordConfirm && (
                            <span className="auth-error" role="alert">
                                {error.passwordConfirm}
                            </span>
                        )}

                    </div>

                    {/* 서버 오류 메시지 */}
                    {message && (
                        <span className="auth-error" role="alert">
                            {message}
                        </span>
                    )}

                    {/* 회원가입 버튼 */}
                    <button
                        type="submit"
                        className="auth-submit"
                        disabled={loading}
                    >
                        {loading
                            ? "처리 중..."
                            : "회원가입"}
                    </button>

                </form>

                {/* 로그인 이동 */}
                <div className="auth-footer">
                    이미 계정이 있으신가요?
                    <Link to="/login">로그인</Link>
                </div>

            </div>
        </section>
    );
}
