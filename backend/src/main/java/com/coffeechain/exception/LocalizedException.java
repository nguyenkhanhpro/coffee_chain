package com.coffeechain.exception;

/**
 * Exception mang khoa thong bao (message key) thay vi chuoi cung.
 * GlobalExceptionHandler dich khoa nay theo ngon ngu cua request (header Accept-Language).
 * Luu y: dung String cho tham so la so (vd String.valueOf(id)) de MessageFormat khong chen dau phan cach hang nghin.
 */
public abstract class LocalizedException extends RuntimeException {

    private final String messageKey;
    private final transient Object[] args;

    protected LocalizedException(String messageKey, Object... args) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = args;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getArgs() {
        return args;
    }
}