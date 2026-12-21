package com.example.hotel.config;

import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.Room;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Демо-данные. times_booked заданы разными, чтобы было видно сортировку рекомендаций;
 * номер 104 выведен из эксплуатации (available=false) и в выдачу не попадает.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (hotelRepository.count() > 0) {
            return;
        }
        Hotel grand = hotelRepository.save(new Hotel("Гранд Отель", "Москва, Тверская ул., 1"));
        Hotel neva = hotelRepository.save(new Hotel("Невский", "Санкт-Петербург, Невский пр., 10"));
        Hotel sea = hotelRepository.save(new Hotel("Морской бриз", "Сочи, Курортный пр., 5"));

        roomRepository.save(new Room(grand, "101", true, 5));
        roomRepository.save(new Room(grand, "102", true, 0));
        roomRepository.save(new Room(grand, "103", true, 2));
        roomRepository.save(new Room(grand, "104", false, 1));
        roomRepository.save(new Room(neva, "201", true, 3));
        roomRepository.save(new Room(neva, "202", true, 0));
        roomRepository.save(new Room(sea, "301", true, 1));
        roomRepository.save(new Room(sea, "302", true, 1));

        log.info("Демо-данные загружены: {} отеля, {} номеров", hotelRepository.count(), roomRepository.count());
    }
}