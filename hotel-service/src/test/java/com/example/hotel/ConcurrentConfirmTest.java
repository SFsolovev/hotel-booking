package com.example.hotel;

import com.example.hotel.dto.AvailabilityRequest;
import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.Room;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import com.example.hotel.service.AvailabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Параллельные попытки занять один номер на пересекающиеся даты: успешна ровно одна. */
@SpringBootTest
@ActiveProfiles("test")
class ConcurrentConfirmTest {

    private static final int THREADS = 10;

    @Autowired AvailabilityService availabilityService;
    @Autowired HotelRepository hotels;
    @Autowired RoomRepository rooms;
    @Autowired RoomReservationRepository reservations;

    private Room room;

    @BeforeEach
    void setUp() {
        TestData.clean(reservations, rooms, hotels);
        Hotel hotel = hotels.save(new Hotel("Гранд", "Москва"));
        room = TestData.room(rooms, hotel, "1", true, 0);
    }

    @Test
    void onlyOneOfConcurrentOverlappingConfirmsSucceeds() throws Exception {
        // given
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        // when
        for (int i = 0; i < THREADS; i++) {
            int n = i;
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    availabilityService.confirm(room.getId(), new AvailabilityRequest("req-" + n, (long) n,
                            LocalDate.of(2030, 5, 1 + n % 3), LocalDate.of(2030, 5, 5)));
                    success.incrementAndGet();
                } catch (RuntimeException e) {
                    rejected.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        // then
        assertThat(success.get()).isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(THREADS - 1);
        assertThat(reservations.count()).isEqualTo(1);
        assertThat(rooms.findById(room.getId()).orElseThrow().getTimesBooked()).isEqualTo(1);
    }
}