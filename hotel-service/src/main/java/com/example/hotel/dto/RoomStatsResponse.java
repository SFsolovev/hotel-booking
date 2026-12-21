package com.example.hotel.dto;

/** Статистика по номеру: сколько раз бронировали и сколько активных блокировок сейчас. */
public record RoomStatsResponse(Long roomId, Long hotelId, String number, boolean available,
                                int timesBooked, long activeReservations) {
}