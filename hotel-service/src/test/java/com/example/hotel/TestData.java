package com.example.hotel;

import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.Room;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** Общие помощники для тестов: JWT нужной роли и очистка БД. */
public final class TestData {

    private TestData() {
    }

    public static RequestPostProcessor asUser() {
        return withRole("USER");
    }

    public static RequestPostProcessor asAdmin() {
        return withRole("ADMIN");
    }

    public static RequestPostProcessor asInternal() {
        return withRole("INTERNAL");
    }

    private static RequestPostProcessor withRole(String role) {
        return jwt().jwt(j -> j.subject(role.toLowerCase()).claim("role", role))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    public static void clean(RoomReservationRepository reservations, RoomRepository rooms, HotelRepository hotels) {
        reservations.deleteAll();
        rooms.deleteAll();
        hotels.deleteAll();
    }

    public static Room room(RoomRepository rooms, Hotel hotel, String number, boolean available, int timesBooked) {
        return rooms.save(new Room(hotel, number, available, timesBooked));
    }
}