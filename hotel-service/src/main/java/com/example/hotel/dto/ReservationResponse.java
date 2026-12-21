package com.example.hotel.dto;

import com.example.hotel.entity.ReservationStatus;
import com.example.hotel.entity.RoomReservation;

import java.time.LocalDate;

public record ReservationResponse(Long id, Long roomId, Long bookingId, String requestId,
                                  LocalDate startDate, LocalDate endDate, ReservationStatus status) {

    public static ReservationResponse from(RoomReservation r) {
        return new ReservationResponse(r.getId(), r.getRoomId(), r.getBookingId(), r.getRequestId(),
                r.getStartDate(), r.getEndDate(), r.getStatus());
    }
}