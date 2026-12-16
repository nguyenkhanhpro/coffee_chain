package com.coffeechain.utils;

import com.coffeechain.models.dto.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Dung trong controller de dong goi du lieu thanh ApiResponse, thong bao dich theo Accept-Language. */
@Component
@RequiredArgsConstructor
public class ApiResponses {

    @Qualifier("messageSource")
    private final MessageSource messages;

    /** 200 voi thong bao chung "Thanh cong". */
    public <T> ApiResponse<T> ok(T data) {
        return ok("response.success", data);
    }

    /** 200 voi thong bao rieng (khoa trong messages.properties). */
    public <T> ApiResponse<T> ok(String messageKey, T data) {
        return ApiResponse.of(HttpStatus.OK, text(messageKey), data);
    }

    /** 200 chi co thong bao, khong co du lieu (vd xoa). */
    public ApiResponse<Void> message(String messageKey) {
        return ApiResponse.of(HttpStatus.OK, text(messageKey), null);
    }

    /** 201 (nho tra ve bang ResponseEntity.created(...) de HTTP status khop voi truong status). */
    public <T> ApiResponse<T> created(String messageKey, T data) {
        return ApiResponse.of(HttpStatus.CREATED, text(messageKey), data);
    }

    private String text(String key) {
        return messages.getMessage(key, null, key, LocaleContextHolder.getLocale());
    }
}