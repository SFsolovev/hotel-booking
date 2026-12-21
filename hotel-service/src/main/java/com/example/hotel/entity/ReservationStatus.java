package com.example.hotel.entity;

public enum ReservationStatus {
    /** Слот заблокирован под бронирование. */
    HELD,
    /** Блокировка снята (компенсация или отмена бронирования). */
    RELEASED
}