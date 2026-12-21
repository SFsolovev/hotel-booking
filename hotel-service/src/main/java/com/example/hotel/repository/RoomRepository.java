package com.example.hotel.repository;

import com.example.hotel.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    /** Блокировка строки номера: параллельные подтверждения одного номера выполняются строго по очереди. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    @Query("select r from Room r join fetch r.hotel where r.available = true")
    List<Room> findAllAvailable();

    @Query("select r from Room r join fetch r.hotel")
    List<Room> findAllWithHotel();

    List<Room> findByHotelId(Long hotelId);

    boolean existsByHotelIdAndNumber(Long hotelId, String number);
}