import { useState, useEffect } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";

import {
    signup,
    resendVerification,
    verifyEmail,
    getVerificationStatus
} from "../../api/memberApi";

import { validateSignup } from "../../models/auth/authModel";

export function useSignupController() {

    const navigate = useNavigate();
    const location = useLocation();
    const { setUser } = useAuth();

    // 회원 정보
    const [form, setForm] = useState({
        email: "",
        nickname: "",
        password: "",
        passwordConfirm: ""
    });

    // 기존 인증 상태 복원 여부
    const [shouldRestore] = useState(() =>
        Boolean(
            location.state?.resumeVerification ||
            location.state?.pendingEmail
        )
    );

    // 회원가입 진행 상태
    const [step, setStep] = useState(
        shouldRestore ? "restoring" : "input"
    );

    // 인증번호 및 유효기간
    const [verificationCode, setVerificationCode] = useState("");
    const [expiresAt, setExpiresAt] = useState(null);
    const [now, setNow] = useState(Date.now());

    // 인증 제한 상태
    const [verificationBlocked, setVerificationBlocked] = useState(false);
    const [sessionExpired, setSessionExpired] = useState(false);

    // 요청 및 오류 상태
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState({});

    // 남은 인증 시간
    const remainingSeconds = expiresAt === null
        ? null
        : Math.max(0, Math.ceil((expiresAt - now) / 1000));

    const expired = remainingSeconds === 0;


    // 인증번호 발송 실패 여부 확인
    useEffect(() => {

        if (
            step !== "pending" ||
            verificationBlocked ||
            sessionExpired ||
            expired ||
            loading
        ) return;

        let active = true;
        let checking = false;

        const timer = setInterval(async () => {

            if (checking) return;

            checking = true;

            try {

                const response = await getVerificationStatus();

                if (!active || !response.success) return;

                if (response.data?.verificationBlocked) {

                    setVerificationBlocked(true);

                    if (response.data.expiresAt == null) {
                        setExpiresAt(null);

                        setMessage(
                            "사용 가능한 인증번호가 없습니다. 잠시 후 다시 요청해 주세요."
                        );
                    }
                }

            } catch (err) {

                if (!active) return;

                if (err.response?.status === 401) {

                    setSessionExpired(true);

                    setMessage(
                        "인증 대기 시간이 만료되었습니다. 다시 로그인해 주세요."
                    );
                }

            } finally {

                checking = false;
            }

        }, 3000);

        return () => {

            active = false;
            clearInterval(timer);
        };

    }, [
        step,
        verificationBlocked,
        sessionExpired,
        expired,
        loading,
        expiresAt
    ]);

    // 기존 이메일 인증 상태 복원
    useEffect(() => {

        if (!shouldRestore) return;

        let active = true;

        async function restoreVerification() {

            try {

                const response = await getVerificationStatus();

                if (!active) return;

                if (response.success && response.data) {

                    const data = response.data;

                    setForm({
                        email: data.email,
                        nickname: "",
                        password: "",
                        passwordConfirm: ""
                    });

                    setExpiresAt(data.expiresAt ?? null);
                    setNow(Date.now());

                    setVerificationBlocked(
                        data.verificationBlocked
                    );

                    setStep("pending");

                } else {

                    setStep("input");
                }

            } catch (err) {

                if (!active) return;

                setStep("input");

                // 임시 인증 세션이 없는 경우 정상적인 회원가입 진행
                if (err.response?.status !== 401) {

                    setMessage(
                        "기존 인증 상태를 확인하지 못했습니다."
                    );
                }
            }
        }

        restoreVerification();

        return () => {
            active = false;
        };

    }, [shouldRestore]);


    // 인증번호 카운트다운
    useEffect(() => {

        if (step !== "pending" || expiresAt === null) return;

        const timer = setInterval(() => {
            setNow(Date.now());
        }, 1000);

        return () => clearInterval(timer);

    }, [step, expiresAt]);


    // 회원가입 완료 후 화면 이동
    useEffect(() => {

        if (step !== "completed") return;

        const from = location.state?.from;

        const path = typeof from === "string"
            ? from
            : from?.pathname
                ? from.pathname + (from.search || "") + (from.hash || "")
                : "/";

        // 인증 화면 및 잘못된 경로 복귀 방지
        const destination =
            path.startsWith("/") &&
            !path.startsWith("//") &&
            !/^\/(login|signup|verify-email)(\/|[?#]|$)/.test(path)
                ? path
                : "/";

        const timer = setTimeout(() => {

            navigate(destination, { replace: true });

        }, 2000);

        return () => clearTimeout(timer);

    }, [step, navigate, location.state]);


    // 회원 정보 입력값 변경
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


    // 인증번호 입력값 변경
    function handleCodeChange(e) {

        const code = e.target.value
            .replace(/[^0-9]/g, "")
            .slice(0, 6);

        setVerificationCode(code);
        setMessage("");
    }


    // 유효성 검증
    function validate() {

        const nextErrors = validateSignup(form);

        setError(nextErrors);

        return Object.keys(nextErrors).length === 0;
    }


    // 인증 대기 상태 전환
    function startVerification(data) {

        // 신규 회원가입 후 인증 화면 새로고침에 대비
        if (step === "input") {

            navigate("/signup", {
                replace: true,
                state: {
                    from: location.state?.from,
                    resumeVerification: true
                }
            });
        }

        setVerificationCode("");
        setExpiresAt(data?.expiresAt ?? null);
        setNow(Date.now());
        setVerificationBlocked(!data);
        setSessionExpired(false);

        setStep("pending");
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

            case "EMAIL_SEND_FAILED":

                setForm(prev => ({
                    ...prev,
                    password: "",
                    passwordConfirm: ""
                }));

                startVerification(null);

                setMessage(
                    "인증번호 발송에 실패했습니다. 잠시 후 다시 요청해 주세요."
                );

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

        if (step !== "input" || loading || !validate()) return;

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

                // 비밀번호 초기화
                setForm({
                    email,
                    nickname,
                    password: "",
                    passwordConfirm: ""
                });

                startVerification(response.data);

            } else {

                handleSignupError(response);
            }

        } catch (err) {

            handleSignupError(err.response?.data);

        } finally {

            setLoading(false);
        }
    }


    // 인증 요청 오류 처리
    function handleVerificationError(data, status) {

        if (status === 401) {

            setSessionExpired(true);

            setMessage(
                "인증 대기 시간이 만료되었습니다. 다시 로그인해 주세요."
            );

            return;
        }

        switch (data?.code) {

            case "VERIFICATION_TOKEN_EXPIRED":

                setVerificationBlocked(true);
                setExpiresAt(Date.now());

                break;

            case "VERIFICATION_ATTEMPTS_EXCEEDED":

                setVerificationBlocked(true);

                break;

            case "ACCOUNT_SUSPENDED":

                setVerificationBlocked(true);
                setSessionExpired(true);

                break;
        }

        setMessage(
            data?.message ||
            "이메일 인증에 실패했습니다."
        );
    }


    // 이메일 인증 및 자동 로그인
    async function handleVerify(e) {

        e.preventDefault();

        if (
            loading ||
            expired ||
            verificationBlocked ||
            sessionExpired
        ) return;

        if (!/^[0-9]{6}$/.test(verificationCode)) {

            setMessage("인증번호 6자리를 입력해 주세요.");

            return;
        }

        setLoading(true);
        setMessage("");

        try {

            const response = await verifyEmail(verificationCode);

            if (response.success && response.data) {

                // 로그인 상태 갱신
                setUser(response.data);

                // 인증번호 초기화
                setVerificationCode("");

                // 회원가입 완료 화면 표시
                setStep("completed");

            } else {

                handleVerificationError(response);
            }

        } catch (err) {

            handleVerificationError(
                err.response?.data,
                err.response?.status
            );

        } finally {

            setLoading(false);
        }
    }


    // 인증번호 재발송
    async function handleResend() {

        if (loading || sessionExpired) return;

        setLoading(true);
        setMessage("");

        try {

            const response = await resendVerification();

            if (response.success) {

                startVerification(response.data);

                setMessage("인증번호 발송을 요청했습니다.");

            } else {

                setMessage(
                    response.message ||
                    "인증번호 재발송에 실패했습니다."
                );
            }

        } catch (err) {

            if (err.response?.status === 401) {

                setSessionExpired(true);

                setMessage(
                    "인증 대기 시간이 만료되었습니다. 다시 로그인해 주세요."
                );

            } else {

                setMessage(
                    err.response?.data?.message ||
                    "인증번호 재발송에 실패했습니다."
                );
            }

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
    };
}