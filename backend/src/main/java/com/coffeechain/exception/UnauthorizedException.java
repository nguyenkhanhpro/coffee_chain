package com.coffeechain.exception;

public class UnauthorizedException extends LocalizedException {
    public UnauthorizedException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
