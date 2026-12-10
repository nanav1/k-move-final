package com.jpoparchive.back.common.response;

// 공통 API 응답
public record ApiResponse<T>(
                             boolean success,
                             String message,
                             T data
) {

    // 요청 성공
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "요청 성공", data);
    }

    // 요청 실패
    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, message, null);
    }
}