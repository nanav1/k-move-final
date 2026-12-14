import { Link } from "react-router-dom";
import { useSignupController } from "../../controllers/auth/useSignupController";
import { MailCheck, CircleCheck } from "lucide-react";

import "./Auth.css";

// SCR-014 회원가입 화면
export default function SignupPage() {

    const {
        form,
        step,
        loading,
        message,
        error,
        verificationCode,
        remainingSeconds,
        expired,
        verificationBlocked,
        sessionExpired,
        handleChange,
        handleCodeChange,
        handleSubmit,
        handleVerify,
        handleResend
    } = useSignupController();

    // 기존 인증 상태 확인 중
    if (step === "restoring") {

        return (
            <section className="auth-page">
                <div className="auth-card">
                    <div className="auth-guide">
                        <p>인증 상태를 확인하고 있습니다.</p>
                    </div>
                </div>
            </section>
        );
    }


    // 이메일 인증 대기 화면
    if (step === "pending") {

        const remainingTime = remainingSeconds === null
            ? "--:--"
            : `${String(Math.floor(remainingSeconds / 60)).padStart(2, "0")}:${String(remainingSeconds % 60).padStart(2, "0")}`;

        return (
            <section className="auth-page">
                <div className="auth-card">

                    <h1>이메일 인증</h1>

                    <div className="auth-guide">

                        <MailCheck size={48} />

                        <strong>{form.email}</strong>

                        <p>인증번호 발송을 요청했습니다. 이메일을 확인해 주세요.
                            <br/>
                            이 화면을 벗어나도 가입하신 이메일과 비밀번호로 로그인하면 24시간 동안 다시 이메일 인증을 진행할 수 있습니다.
                        </p>

                    </div>

                    <form
                        className="auth-form"
                        onSubmit={handleVerify}
                        noValidate
                    >

                        {/* 인증번호 입력 */}
                        <div className="auth-field">

                            <label htmlFor="verificationCode">
                                인증번호
                            </label>

                            <div className="auth-code-field">

                                <input
                                    id="verificationCode"
                                    type="text"
                                    inputMode="numeric"
                                    autoComplete="one-time-code"
                                    placeholder="인증번호 6자리"
                                    maxLength={6}
                                    value={verificationCode}
                                    onChange={handleCodeChange}
                                    disabled={
                                        loading ||
                                        expired ||
                                        verificationBlocked ||
                                        sessionExpired
                                    }
                                />

                                <span className="auth-countdown">
                                    {remainingTime}
                                </span>

                            </div>

                        </div>

                        {/* 인증 결과 */}
                        {message && (
                            <p className="auth-message" role="status">
                                {message}
                            </p>
                        )}

                        {/* 인증번호 만료 안내 */}
                        {expired && !message && (
                            <p className="auth-error">
                                인증번호가 만료되었습니다.
                            </p>
                        )}

                        {/* 인증 버튼 */}
                        <button
                            type="submit"
                            className="auth-submit"
                            disabled={
                                loading ||
                                expired ||
                                verificationBlocked ||
                                sessionExpired ||
                                verificationCode.length !== 6
                            }
                        >
                            {loading ? "처리 중..." : "인증하기"}
                        </button>

                    </form>

                    {/* 인증번호 재발송 */}
                    <button
                        type="button"
                        className="auth-resend"
                        onClick={handleResend}
                        disabled={loading || sessionExpired}
                    >
                        인증번호 재발송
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


    // 회원가입 완료 화면
    if (step === "completed") {

        return (
            <section className="auth-page">
                <div className="auth-card">

                    <div className="auth-guide">

                        <CircleCheck size={48} />

                        <h1>회원가입이 완료되었습니다.</h1>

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
