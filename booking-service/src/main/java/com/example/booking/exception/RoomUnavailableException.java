package com.example.booking.exception;

/** Hotel Service ответил 409: номер занят на эти даты. Повторять такой вызов бессмысленно. */
public class RoomUnavailableException extends ConflictException {

    public RoomUnavailableException(String message) {
        super(message);
    }
}