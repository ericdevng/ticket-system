package com.ticketsystem.interfaces.rest.dto;

public record ApiSuccessResponse<T>(
        boolean success,
        String message,
        T data
) {

    public static <T> ApiSuccessResponse<T> ok(T data) {
        return new ApiSuccessResponse<>(true, "OK", data);
    }

    public static <T> ApiSuccessResponse<T> ok(String message, T data) {
        return new ApiSuccessResponse<>(true, message, data);
    }
}
