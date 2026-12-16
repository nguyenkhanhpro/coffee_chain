package com.coffeechain.exception;

/** 404. Vd new ResourceNotFoundException("branch.notFound", String.valueOf(id)). */
public class ResourceNotFoundException extends LocalizedException {
    public ResourceNotFoundException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}