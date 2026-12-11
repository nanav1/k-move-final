import { useState } from "react";
import { signup, resendVerification } from "../../api/memberApi";
import { validateSignup } from "../../models/auth/authModel";

export function useSignupController() {

    // 회원 정보
    const [form, setForm] = useState({
        email: "",
        nickname: "",
        password: "",
        passwordConfirm: ""
    });

    // 회원가입 진행 상태
    const [step, setStep] = useState("input");

    // 요청 및 오류 상태
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState("");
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

        const nextErrors = validateSignup(form);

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


    // View에서 사용할 상태 및 함수
    return {
        form,
        step,
        loading,
        message,
        error,
        handleChange,
        handleSubmit,
        handleResend
    };
}