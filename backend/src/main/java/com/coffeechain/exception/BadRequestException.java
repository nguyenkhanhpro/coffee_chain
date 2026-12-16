package com.coffeechain.exception;

/** 400. Tham so la khoa trong messages.properties, vd new BadRequestException("file.type.invalid"). */
public class BadRequestException extends LocalizedException {
    public BadRequestException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}