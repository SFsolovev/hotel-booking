package com.example.hotel.dto;

import java.time.LocalDate;

/**
 * Загруженность отеля на дату: occupiedRooms — номера с активной блокировкой на эту дату,
 * occupancyRate = occupiedRooms / availableRooms (0..1).
 */
public record HotelStatsResponse(Long hotelId, String name, LocalDate date,
                                 int totalRooms, int availableRooms, int occupiedRooms,
                                 double occupancyRate, long totalBookings) {
}