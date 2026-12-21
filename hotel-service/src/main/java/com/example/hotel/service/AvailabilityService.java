package com.example.hotel.service;

import com.example.hotel.dto.AvailabilityRequest;
import com.example.hotel.dto.ReservationResponse;
import com.example.hotel.entity.ReservationStatus;
import com.example.hotel.entity.Room;
import com.example.hotel.entity.RoomReservation;
import com.example.hotel.exception.ConflictException;
import com.example.hotel.exception.NotFoundException;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Шаги саги на стороне Hotel Service.
 * Оба метода идемпотентны по requestId и выполняются под блокировкой строки номера
 * (SELECT ... FOR UPDATE), поэтому параллельные брони одного номера не создают пересечений.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final RoomRepository roomRepository;
    private final RoomReservationRepository reservationRepository;

    @Transactional
    public ReservationResponse confirm(Long roomId, AvailabilityRequest request) {
        DateRules.validate(request.startDate(), request.endDate());
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new NotFoundException("Номер " + roomId + " не найден"));

        Optional<RoomReservation> existing = reservationRepository.findByRequestId(request.requestId());
        if (existing.isPresent()) {
            RoomReservation r = existing.get();
            if (!r.getRoomId().equals(roomId)) {
                throw new ConflictException("requestId уже использован для другого номера");
            }
            log.info("Повторный confirm requestId={} — возвращаем прежний результат ({})",
                    request.requestId(), r.getStatus());
            return ReservationResponse.from(r);
        }

        if (!room.isAvailable()) {
            throw new ConflictException("Номер " + roomId + " выведен из эксплуатации");
        }
        if (reservationRepository.existsOverlap(roomId, ReservationStatus.HELD,
                request.startDate(), request.endDate())) {
            log.info("Номер {} занят на {} — {}", roomId, request.startDate(), request.endDate());
            throw new ConflictException("Номер " + roomId + " занят на выбранные даты");
        }

        RoomReservation reservation = new RoomReservation();
        reservation.setRoomId(roomId);
        reservation.setBookingId(request.bookingId());
        reservation.setRequestId(request.requestId());
        reservation.setStartDate(request.startDate());
        reservation.setEndDate(request.endDate());
        reservation.setStatus(ReservationStatus.HELD);
        reservationRepository.save(reservation);
        room.setTimesBooked(room.getTimesBooked() + 1);

        log.info("Номер {} заблокирован: requestId={}, период {} — {}, timesBooked={}",
                roomId, request.requestId(), request.startDate(), request.endDate(), room.getTimesBooked());
        return ReservationResponse.from(reservation);
    }

    /** Компенсация: снимает блокировку. Если блокировки нет или она уже снята — ничего не делает. */
    @Transactional
    public void release(Long roomId, String requestId) {
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new NotFoundException("Номер " + roomId + " не найден"));
        Optional<RoomReservation> existing = reservationRepository.findByRequestId(requestId);
        if (existing.isEmpty() || !existing.get().getRoomId().equals(roomId)) {
            log.info("Release requestId={}: блокировки не было, действий не требуется", requestId);
            return;
        }
        RoomReservation reservation = existing.get();
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            log.info("Release requestId={}: блокировка уже снята ранее", requestId);
            return;
        }
        reservation.setStatus(ReservationStatus.RELEASED);
        room.setTimesBooked(Math.max(0, room.getTimesBooked() - 1));
        log.info("Блокировка номера {} снята: requestId={}", roomId, requestId);
    }
}