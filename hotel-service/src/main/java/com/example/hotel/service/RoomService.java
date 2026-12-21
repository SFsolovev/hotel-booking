package com.example.hotel.service;

import com.example.hotel.dto.RoomRequest;
import com.example.hotel.dto.RoomResponse;
import com.example.hotel.dto.RoomStatsResponse;
import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.ReservationStatus;
import com.example.hotel.entity.Room;
import com.example.hotel.exception.BadRequestException;
import com.example.hotel.exception.ConflictException;
import com.example.hotel.exception.NotFoundException;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomService {

    /** Порядок рекомендаций: реже бронируемые номера первыми, при равенстве — по id. */
    static final Comparator<Room> LEAST_BOOKED_FIRST =
            Comparator.comparingInt(Room::getTimesBooked).thenComparing(Room::getId);

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final RoomReservationRepository reservationRepository;

    /** Свободные номера: available=true и (если даты заданы) нет пересекающихся блокировок. */
    @Transactional(readOnly = true)
    public List<RoomResponse> findFree(Long hotelId, LocalDate startDate, LocalDate endDate) {
        return freeRooms(hotelId, startDate, endDate).stream()
                .sorted(Comparator.comparing(Room::getId))
                .map(RoomResponse::from)
                .toList();
    }

    /** Те же свободные номера, отсортированные по возрастанию times_booked — для равномерной загрузки. */
    @Transactional(readOnly = true)
    public List<RoomResponse> recommend(Long hotelId, LocalDate startDate, LocalDate endDate) {
        return freeRooms(hotelId, startDate, endDate).stream()
                .sorted(LEAST_BOOKED_FIRST)
                .map(RoomResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return RoomResponse.from(getRoom(id));
    }

    @Transactional
    public RoomResponse create(RoomRequest request) {
        Hotel hotel = hotelRepository.findById(request.hotelId())
                .orElseThrow(() -> new NotFoundException("Отель " + request.hotelId() + " не найден"));
        if (roomRepository.existsByHotelIdAndNumber(hotel.getId(), request.number())) {
            throw new ConflictException("Номер " + request.number() + " уже есть в отеле");
        }
        boolean available = request.available() == null || request.available();
        Room saved = roomRepository.save(new Room(hotel, request.number(), available, 0));
        log.info("Создан номер id={} в отеле id={}", saved.getId(), hotel.getId());
        return RoomResponse.from(saved);
    }

    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = getRoom(id);
        if (!room.getHotel().getId().equals(request.hotelId())) {
            throw new BadRequestException("Перенос номера в другой отель не поддерживается");
        }
        if (!room.getNumber().equals(request.number())
                && roomRepository.existsByHotelIdAndNumber(request.hotelId(), request.number())) {
            throw new ConflictException("Номер " + request.number() + " уже есть в отеле");
        }
        room.setNumber(request.number());
        if (request.available() != null) {
            room.setAvailable(request.available());
        }
        return RoomResponse.from(room);
    }

    @Transactional
    public void delete(Long id) {
        Room room = getRoom(id);
        if (reservationRepository.existsByRoomIdAndStatus(id, ReservationStatus.HELD)) {
            throw new ConflictException("У номера есть активные бронирования, удаление невозможно");
        }
        reservationRepository.deleteByRoomId(id);
        roomRepository.delete(room);
    }

    /** Статистика по всем номерам: самые востребованные сверху. */
    @Transactional(readOnly = true)
    public List<RoomStatsResponse> stats() {
        Map<Long, Long> active = new HashMap<>();
        for (Object[] row : reservationRepository.countByRoomAndStatus(ReservationStatus.HELD)) {
            active.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return roomRepository.findAllWithHotel().stream()
                .sorted(Comparator.comparingInt(Room::getTimesBooked).reversed().thenComparing(Room::getId))
                .map(r -> new RoomStatsResponse(r.getId(), r.getHotel().getId(), r.getNumber(), r.isAvailable(),
                        r.getTimesBooked(), active.getOrDefault(r.getId(), 0L)))
                .toList();
    }

    private List<Room> freeRooms(Long hotelId, LocalDate startDate, LocalDate endDate) {
        Set<Long> busy = Set.of();
        if (startDate != null || endDate != null) {
            DateRules.validate(startDate, endDate);
            busy = reservationRepository.findBusyRoomIds(ReservationStatus.HELD, startDate, endDate);
        }
        Set<Long> busyIds = busy;
        return roomRepository.findAllAvailable().stream()
                .filter(r -> hotelId == null || r.getHotel().getId().equals(hotelId))
                .filter(r -> !busyIds.contains(r.getId()))
                .toList();
    }

    private Room getRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Номер " + id + " не найден"));
    }
}