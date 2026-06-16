package com.aloha.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {

    private int code;
    private String message;
    private T data;

    @SuppressWarnings("unchecked")
    public static <T> Result<T> success() {
        return new Result<>(200, "ok", null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(200, "ok", data);
    }

    @SuppressWarnings("unchecked")
    public static <T> Result<T> fail(String message) {
        return new Result<>(500, message, null);
    }

    @SuppressWarnings("unchecked")
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
