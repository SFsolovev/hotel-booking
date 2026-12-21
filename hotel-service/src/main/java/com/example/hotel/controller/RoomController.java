package com.example.hotel.controller;

import com.example.hotel.dto.AvailabilityRequest;
import com.example.hotel.dto.ReleaseRequest;
import com.example.hotel.dto.ReservationResponse;
import com.example.hotel.dto.RoomRequest;
import com.example.hotel.dto.RoomResponse;
import com.example.hotel.dto.RoomStatsResponse;
import com.example.hotel.service.AvailabilityService;
import com.example.hotel.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Номера")
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;
    private final AvailabilityService availabilityService;

    @Operation(summary = "Свободные номера (фильтры: отель, период)")
    @GetMapping
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public List<RoomResponse> findFree(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return roomService.findFree(hotelId, startDate, endDate);
    }

    @Operation(summary = "Рекомендованные номера: свободные, по возрастанию times_booked")
    @GetMapping("/recommend")
    @PreAuthorize("hasAnyRole('USER','ADMIN','INTERNAL')")
    public List<RoomResponse> recommend(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return roomService.recommend(hotelId, startDate, endDate);
    }

    @Operation(summary = "Статистика бронирований по номерам (ADMIN)")
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public List<RoomStatsResponse> stats() {
        return roomService.stats();
    }

    @Operation(summary = "Номер по id")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public RoomResponse findById(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @Operation(summary = "Добавить номер в отель (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return roomService.create(request);
    }

    @Operation(summary = "Изменить номер (ADMIN)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @Operation(summary = "Удалить номер (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        roomService.delete(id);
    }

    @Operation(summary = "Временная блокировка номера на период (INTERNAL, шаг саги)")
    @PostMapping("/{id}/confirm-availability")
    @PreAuthorize("hasRole('INTERNAL')")
    public ReservationResponse confirmAvailability(@PathVariable Long id,
                                                   @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.confirm(id, request);
    }

    @Operation(summary = "Снять блокировку (INTERNAL, компенсация)")
    @PostMapping("/{id}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INTERNAL')")
    public void release(@PathVariable Long id, @Valid @RequestBody ReleaseRequest request) {
        availabilityService.release(id, request.requestId());
    }
}