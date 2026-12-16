package com.coffeechain.models.dto.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatusCode;

import java.util.Map;

/**
 * Khung response chung cho moi API. Thu tu truong trong JSON: status, success, message, data, errors.
 *
 * <pre>
 * Thanh cong: {"status":200,"success":true,"message":"Thành công","data":{...}}
 * Loi:        {"status":400,"success":false,"message":"...","data":null,"errors":{"name":"..."}}
 * </pre>
 * "errors" chi xuat hien khi co loi theo tung truong (validation).
 */
public record ApiResponse<T>(
        int status,
        boolean success,
        String message,
        T data,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> errors) {

    public static <T> ApiResponse<T> of(HttpStatusCode status, String message, T data) {
        return new ApiResponse<>(status.value(), status.is2xxSuccessful(), message, data, null);
    }

    public static <T> ApiResponse<T> error(HttpStatusCode status, String message, Map<String, String> errors) {
        return new ApiResponse<>(status.value(), false, message, null, errors);
    }
}