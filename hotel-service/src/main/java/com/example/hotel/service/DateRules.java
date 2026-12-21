package com.example.hotel.service;

import com.example.hotel.exception.BadRequestException;

import java.time.LocalDate;

/** Период проживания [startDate, endDate): дата выезда строго позже даты заезда. */
final class DateRules {

    private DateRules() {
    }

    static void validate(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("Нужно указать обе даты: startDate и endDate");
        }
        if (!endDate.isAfter(startDate)) {
            throw new BadRequestException("endDate должна быть позже startDate");
        }
    }
}