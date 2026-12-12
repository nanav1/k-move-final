package com.jpoparchive.back.common.response;

// 공통 API 응답
public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data
) {

    // 요청 성공
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, null, "요청 성공", data);
    }

    // 일반적인 요청 실패
    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, null, message, null);
    }

    // 오류 코드를 포함한 요청 실패
    public static <T> ApiResponse<T> fail(String code, String message) {
        return new ApiResponse<>(false, code, message, null);
    }
}