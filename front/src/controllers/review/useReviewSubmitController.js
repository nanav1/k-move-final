import { useState, useRef } from "react";


// 공통 후기 저장 Controller
export function useReviewSubmitController({
    validate,
    saveReview = null,
    onSuccess = null,
}) {

    const [submitting, setSubmitting] = useState(false);
    const [submitError, setSubmitError] = useState("");

    const submittingRef = useRef(false);


    // 후기 등록·수정
    async function submitReview() {

        if (submittingRef.current) return;

        setSubmitError("");

        // 입력값 검증
        const validationError = validate();

        if (validationError) {
            setSubmitError(validationError);
            return;
        }

        // API 연동 전 임시 처리
        if (!saveReview) {
            setSubmitError("저장 API 연동 준비 중입니다.");
            return;
        }

        submittingRef.current = true;
        setSubmitting(true);

        try {

            const result = await saveReview();

            onSuccess?.(result);

        } catch (err) {

            setSubmitError(
                err.response?.data?.message ||
                err.message ||
                "기록을 저장하지 못했습니다."
            );

        } finally {

            submittingRef.current = false;
            setSubmitting(false);
        }
    }


    return {
        submitting,
        submitError,
        setSubmitError,
        submitReview,
    };
}