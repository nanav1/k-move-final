import { useState } from "react";
import { useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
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

    // 로그인 성공 후 이동 경로
    const from = location.state?.from;

    const redirectPath = from?.pathname
        ? from.pathname + (from.search || "") + (from.hash || "")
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
    }


    // 유효성 검증
    function validate() {

        const nextErrors = validateLogin(form);

        setError(nextErrors);

        return Object.keys(nextErrors).length === 0;
    }


    // 로그인 API 오류 처리
    function handleLoginError(data, email) {

        // 이메일 미인증 회원
        if (data?.code === "EMAIL_NOT_VERIFIED") {

            navigate("/signup", {
                replace: true,
                state: {
                    pendingEmail: email,
                    from
                }
            });

            return;
        }

        setMessage(
            data?.message ||
            "로그인에 실패했습니다."
        );
    }


    // 로그인 요청
    async function handleSubmit(e) {

        e.preventDefault();

        if (loading || authLoading || !validate()) return;

        setLoading(true);
        setMessage("");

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


    // View에서 사용할 상태 및 함수
    return {
        form,
        loading,
        authLoading,
        error,
        message,
        handleChange,
        handleSubmit
    };
}