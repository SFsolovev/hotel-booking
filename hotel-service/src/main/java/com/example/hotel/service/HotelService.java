package com.example.hotel.service;

import com.example.hotel.dto.HotelRequest;
import com.example.hotel.dto.HotelResponse;
import com.example.hotel.dto.HotelStatsResponse;
import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.ReservationStatus;
import com.example.hotel.entity.Room;
import com.example.hotel.exception.ConflictException;
import com.example.hotel.exception.NotFoundException;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelService {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final RoomReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public List<HotelResponse> findAll(String name) {
        List<Hotel> hotels = (name == null || name.isBlank())
                ? hotelRepository.findAll(Sort.by("id"))
                : hotelRepository.findByNameContainingIgnoreCaseOrderByIdAsc(name);
        return hotels.stream().map(HotelResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public HotelResponse findById(Long id) {
        return HotelResponse.from(getHotel(id));
    }

    @Transactional
    public HotelResponse create(HotelRequest request) {
        Hotel saved = hotelRepository.save(new Hotel(request.name(), request.address()));
        log.info("Создан отель id={}", saved.getId());
        return HotelResponse.from(saved);
    }

    @Transactional
    public HotelResponse update(Long id, HotelRequest request) {
        Hotel hotel = getHotel(id);
        hotel.setName(request.name());
        hotel.setAddress(request.address());
        return HotelResponse.from(hotel);
    }

    @Transactional
    public void delete(Long id) {
        Hotel hotel = getHotel(id);
        List<Room> rooms = roomRepository.findByHotelId(id);
        boolean hasActive = rooms.stream()
                .anyMatch(r -> reservationRepository.existsByRoomIdAndStatus(r.getId(), ReservationStatus.HELD));
        if (hasActive) {
            throw new ConflictException("В отеле есть активные бронирования, удаление невозможно");
        }
        rooms.forEach(r -> reservationRepository.deleteByRoomId(r.getId()));
        roomRepository.deleteAll(rooms);
        hotelRepository.delete(hotel);
        log.info("Удалён отель id={} вместе с {} номерами", id, rooms.size());
    }

    /** Загруженность всех отелей на дату (по умолчанию — сегодня). */
    @Transactional(readOnly = true)
    public List<HotelStatsResponse> stats(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now();
        Set<Long> busy = reservationRepository.findBusyRoomIds(ReservationStatus.HELD, day, day.plusDays(1));
        Map<Long, List<Room>> roomsByHotel = roomRepository.findAllWithHotel().stream()
                .collect(Collectors.groupingBy(r -> r.getHotel().getId()));

        return hotelRepository.findAll(Sort.by("id")).stream().map(hotel -> {
            List<Room> rooms = roomsByHotel.getOrDefault(hotel.getId(), List.of());
            int available = (int) rooms.stream().filter(Room::isAvailable).count();
            int occupied = (int) rooms.stream().filter(r -> busy.contains(r.getId())).count();
            long totalBookings = rooms.stream().mapToLong(Room::getTimesBooked).sum();
            double rate = available == 0 ? 0.0 : Math.round(occupied * 100.0 / available) / 100.0;
            return new HotelStatsResponse(hotel.getId(), hotel.getName(), day,
                    rooms.size(), available, occupied, rate, totalBookings);
        }).toList();
    }

    Hotel getHotel(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Отель " + id + " не найден"));
    }
}