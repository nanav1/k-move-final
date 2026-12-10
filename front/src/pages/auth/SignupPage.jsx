
import { Link } from "react-router-dom";
import { useState } from "react";
import { MailCheck } from "lucide-react";
import { signup, resendVerification } from "../../api/memberApi";

import "./Auth.css";

// SCR-014 회원가입 화면
export default function SignupPage() {

    // 회원 정보
    const [form, setForm] = useState({
        email: "",
        nickname: "",
        password: "",
        passwordConfirm: ""
    });

    // 회원가입 진행 상태
    const [step, setStep] = useState("input");

    // 요청 처리 상태
    const [loading, setLoading] = useState(false);

    // API 관련 메시지
    const [message, setMessage] = useState("");

    // 입력 오류
    const [error, setError] = useState({});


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
    }


    // 유효성 검증
    function validate() {

        const nextErrors = {};

        // 이메일 형식
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
            nextErrors.email = "올바른 이메일 주소를 입력해주세요.";
        }

        // 닉네임 길이
        if (form.nickname.trim().length < 2 ||
            form.nickname.trim().length > 20) {

            nextErrors.nickname = "닉네임은 2~20자로 입력해주세요.";
        }

        // 비밀번호 길이
        if (form.password.length < 8) {
            nextErrors.password = "비밀번호는 8자 이상이어야 합니다.";
        }

        // 비밀번호 일치 여부
        if (!form.passwordConfirm ||
            form.password !== form.passwordConfirm) {

            nextErrors.passwordConfirm = "비밀번호를 확인해주세요.";
        }

        setError(nextErrors);

        return Object.keys(nextErrors).length === 0;
    }


    // 회원가입 API 오류 처리
    function handleSignupError(data) {

        switch (data?.code) {

            case "EMAIL_DUPLICATED":

                setError(prev => ({
                    ...prev,
                    email: "이미 등록된 이메일입니다."
                }));

                break;

            case "NICKNAME_DUPLICATED":

                setError(prev => ({
                    ...prev,
                    nickname: "이미 사용 중인 닉네임입니다."
                }));

                break;

            default:

                setMessage(
                    data?.message ||
                    "회원가입 요청에 실패했습니다."
                );
        }
    }


    // 회원가입 요청
    async function handleSubmit(e) {

        e.preventDefault();

        if (loading || !validate()) return;

        setLoading(true);
        setMessage("");

        const email = form.email.trim();
        const nickname = form.nickname.trim();

        try {
            const response = await signup({
                email,
                nickname,
                password: form.password
            });

            if (response.success) {

                // 회원 정보 정리 및 비밀번호 초기화
                setForm({
                    email,
                    nickname,
                    password: "",
                    passwordConfirm: ""
                });

                setStep("pending");

            } else {
                handleSignupError(response);
            }

        } catch (err) {
            handleSignupError(err.response?.data);

        } finally {
            setLoading(false);
        }
    }


    // 인증 메일 재발송
    async function handleResend() {

        if (loading) return;

        setLoading(true);
        setMessage("");

        try {
            const response = await resendVerification(
                form.email.trim()
            );

            setMessage(
                response.success
                    ? "인증 메일을 다시 발송했습니다."
                    : response.message || "재발송에 실패했습니다."
            );

        } catch (err) {
            setMessage(
                err.response?.data?.message ||
                "인증 메일 재발송에 실패했습니다."
            );

        } finally {
            setLoading(false);
        }
    }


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
