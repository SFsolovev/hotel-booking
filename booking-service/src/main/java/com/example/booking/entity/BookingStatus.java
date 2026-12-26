package com.example.booking.entity;

/** PENDING -> CONFIRMED при успешном подтверждении; PENDING -> CANCELLED при сбое (с компенсацией) или отмене. */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED
}