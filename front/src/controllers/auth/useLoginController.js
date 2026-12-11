import { useState } from "react";
import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import { resendVerification } from "../../api/memberApi";
import { validateLogin } from "../../models/auth/authModel";

export function useLoginController() {

    const navigate = useNavigate();
    const location = useLocation();
    const { login, loading: authLoading } = useAuth();

    // 로그인 정보
    const [form, setForm] = useState({
        email: "",
        password: ""
    });

    // 요청 및 오류 상태
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState({});
    const [message, setMessage] = useState("");

    // 이메일 인증 관련 상태
    const [unverifiedEmail, setUnverifiedEmail] = useState("");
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

        const nextErrors = validateLogin(form);

        setError(nextErrors);

        return Object.keys(nextErrors).length === 0;
    }


    // 로그인 API 오류 처리
    function handleLoginError(data, email) {

        if (data?.code === "EMAIL_NOT_VERIFIED") {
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
            handleLoginError(err.response?.data, email);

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
                unverifiedEmail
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


    // View에서 사용할 상태 및 함수
    return {
        form,
        loading,
        authLoading,
        error,
        message,
        unverifiedEmail,
        resending,
        resendMessage,
        handleChange,
        handleSubmit,
        handleResend
    };
}