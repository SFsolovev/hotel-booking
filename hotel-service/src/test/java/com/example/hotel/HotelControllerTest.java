package com.example.hotel;

import com.example.hotel.entity.Hotel;
import com.example.hotel.repository.HotelRepository;
import com.example.hotel.repository.RoomRepository;
import com.example.hotel.repository.RoomReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.example.hotel.TestData.asAdmin;
import static com.example.hotel.TestData.asUser;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HotelControllerTest {

    @Autowired MockMvc mvc;
    @Autowired HotelRepository hotels;
    @Autowired RoomRepository rooms;
    @Autowired RoomReservationRepository reservations;

    @BeforeEach
    void setUp() {
        TestData.clean(reservations, rooms, hotels);
    }

    @Test
    void adminCreatesHotel() throws Exception {
        // when / then
        mvc.perform(post("/api/hotels").with(asAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Тест\",\"address\":\"Москва\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Тест"));
    }

    @Test
    void userCannotCreateHotel() throws Exception {
        mvc.perform(post("/api/hotels").with(asUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Тест\",\"address\":\"Москва\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/hotels"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createHotelWithBlankNameIsBadRequest() throws Exception {
        mvc.perform(post("/api/hotels").with(asAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"address\":\"Москва\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void userListsHotelsWithNameFilter() throws Exception {
        // given
        hotels.save(new Hotel("Гранд", "Москва"));
        hotels.save(new Hotel("Невский", "СПб"));

        // when / then
        mvc.perform(get("/api/hotels").param("name", "гран").with(asUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Гранд"));
    }

    @Test
    void unknownHotelIsNotFound() throws Exception {
        mvc.perform(get("/api/hotels/999").with(asUser()))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminDeletesHotelWithRooms() throws Exception {
        // given
        Hotel hotel = hotels.save(new Hotel("Удаляемый", "Москва"));
        TestData.room(rooms, hotel, "1", true, 0);

        // when
        mvc.perform(delete("/api/hotels/" + hotel.getId()).with(asAdmin()))
                .andExpect(status().isNoContent());

        // then
        org.assertj.core.api.Assertions.assertThat(rooms.count()).isZero();
    }
}