package com.example.hotel.repository;

import com.example.hotel.entity.ReservationStatus;
import com.example.hotel.entity.RoomReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface RoomReservationRepository extends JpaRepository<RoomReservation, Long> {

    Optional<RoomReservation> findByRequestId(String requestId);

    /** Есть ли активная блокировка номера, пересекающаяся с периодом [startDate, endDate). */
    @Query("""
            select count(rr) > 0 from RoomReservation rr
            where rr.roomId = :roomId and rr.status = :status
              and rr.startDate < :endDate and rr.endDate > :startDate
            """)
    boolean existsOverlap(@Param("roomId") Long roomId,
                          @Param("status") ReservationStatus status,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate);

    /** Номера, занятые хотя бы на один день периода [startDate, endDate). */
    @Query("""
            select distinct rr.roomId from RoomReservation rr
            where rr.status = :status and rr.startDate < :endDate and rr.endDate > :startDate
            """)
    Set<Long> findBusyRoomIds(@Param("status") ReservationStatus status,
                              @Param("startDate") LocalDate startDate,
                              @Param("endDate") LocalDate endDate);

    /** Количество активных блокировок по номерам: [roomId, count]. */
    @Query("select rr.roomId, count(rr) from RoomReservation rr where rr.status = :status group by rr.roomId")
    List<Object[]> countByRoomAndStatus(@Param("status") ReservationStatus status);

    boolean existsByRoomIdAndStatus(Long roomId, ReservationStatus status);

    void deleteByRoomId(Long roomId);
}