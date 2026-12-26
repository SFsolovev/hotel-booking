package com.example.booking.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Базовое бизнес-исключение: несёт HTTP-статус, который вернёт API. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}