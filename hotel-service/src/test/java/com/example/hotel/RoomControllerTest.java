package com.example.hotel;

import com.example.hotel.entity.Hotel;
import com.example.hotel.entity.Room;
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
import org.springframework.test.web.servlet.ResultActions;

import static com.example.hotel.TestData.asAdmin;
import static com.example.hotel.TestData.asInternal;
import static com.example.hotel.TestData.asUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoomControllerTest {

    @Autowired MockMvc mvc;
    @Autowired HotelRepository hotels;
    @Autowired RoomRepository rooms;
    @Autowired RoomReservationRepository reservations;

    private Hotel hotel;

    @BeforeEach
    void setUp() {
        TestData.clean(reservations, rooms, hotels);
        hotel = hotels.save(new Hotel("Гранд", "Москва"));
    }

    @Test
    void recommendSortsByTimesBookedThenById() throws Exception {
        // given: два номера с одинаковым счётчиком — порядок по id
        Room a = TestData.room(rooms, hotel, "A", true, 5);
        Room b = TestData.room(rooms, hotel, "B", true, 1);
        Room c = TestData.room(rooms, hotel, "C", true, 1);
        TestData.room(rooms, hotel, "D", false, 0); // на ремонте — не рекомендуется

        // when / then
        mvc.perform(get("/api/rooms/recommend").with(asUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(contains(
                        b.getId().intValue(), c.getId().intValue(), a.getId().intValue())));
    }

    @Test
    void freeRoomsExcludeRoomsBusyOnRequestedDates() throws Exception {
        // given
        Room busy = TestData.room(rooms, hotel, "1", true, 0);
        Room free = TestData.room(rooms, hotel, "2", true, 0);
        confirm(busy.getId(), "req-1", "2030-01-10", "2030-01-15").andExpect(status().isOk());

        // when / then: пересечение — занят
        mvc.perform(get("/api/rooms").with(asUser())
                        .param("startDate", "2030-01-12").param("endDate", "2030-01-13"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(free.getId()));

        // день выезда свободен для нового заезда
        mvc.perform(get("/api/rooms").with(asUser())
                        .param("startDate", "2030-01-15").param("endDate", "2030-01-16"))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void confirmIsIdempotentByRequestId() throws Exception {
        // given
        Room room = TestData.room(rooms, hotel, "1", true, 0);

        // when: один и тот же запрос пришёл дважды
        confirm(room.getId(), "req-same", "2030-02-01", "2030-02-03").andExpect(status().isOk());
        confirm(room.getId(), "req-same", "2030-02-01", "2030-02-03").andExpect(status().isOk());

        // then: одна блокировка, счётчик увеличен один раз
        assertThat(reservations.count()).isEqualTo(1);
        assertThat(rooms.findById(room.getId()).orElseThrow().getTimesBooked()).isEqualTo(1);
    }

    @Test
    void overlappingConfirmIsConflict() throws Exception {
        Room room = TestData.room(rooms, hotel, "1", true, 0);
        confirm(room.getId(), "req-1", "2030-03-01", "2030-03-05").andExpect(status().isOk());

        confirm(room.getId(), "req-2", "2030-03-04", "2030-03-06").andExpect(status().isConflict());
    }

    @Test
    void releaseFreesSlotAndIsIdempotent() throws Exception {
        // given
        Room room = TestData.room(rooms, hotel, "1", true, 0);
        confirm(room.getId(), "req-1", "2030-04-01", "2030-04-05").andExpect(status().isOk());

        // when: компенсация дважды
        release(room.getId(), "req-1").andExpect(status().isNoContent());
        release(room.getId(), "req-1").andExpect(status().isNoContent());

        // then: счётчик вернулся, слот снова можно занять
        assertThat(rooms.findById(room.getId()).orElseThrow().getTimesBooked()).isZero();
        confirm(room.getId(), "req-2", "2030-04-01", "2030-04-05").andExpect(status().isOk());
    }

    @Test
    void releaseOfUnknownRequestIsNoOp() throws Exception {
        Room room = TestData.room(rooms, hotel, "1", true, 0);
        release(room.getId(), "never-existed").andExpect(status().isNoContent());
    }

    @Test
    void userCannotCallInternalEndpoints() throws Exception {
        Room room = TestData.room(rooms, hotel, "1", true, 0);
        mvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability").with(asUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("x", "2030-01-01", "2030-01-02")))
                .andExpect(status().isForbidden());
    }

    @Test
    void confirmWithInvalidDatesIsBadRequest() throws Exception {
        Room room = TestData.room(rooms, hotel, "1", true, 0);
        confirm(room.getId(), "req-1", "2030-01-05", "2030-01-05").andExpect(status().isBadRequest());
    }

    @Test
    void adminSeesRoomStats() throws Exception {
        Room popular = TestData.room(rooms, hotel, "1", true, 7);
        TestData.room(rooms, hotel, "2", true, 1);

        mvc.perform(get("/api/rooms/stats").with(asAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomId").value(popular.getId()))
                .andExpect(jsonPath("$[0].timesBooked").value(7));

        mvc.perform(get("/api/hotels/stats").with(asAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalRooms").value(2))
                .andExpect(jsonPath("$[0].totalBookings").value(8));
    }

    @Test
    void adminCreatesRoomAndDuplicateNumberIsConflict() throws Exception {
        String json = "{\"hotelId\":" + hotel.getId() + ",\"number\":\"501\"}";
        mvc.perform(post("/api/rooms").with(asAdmin()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.timesBooked").value(0));
        mvc.perform(post("/api/rooms").with(asAdmin()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    private ResultActions confirm(Long roomId, String requestId, String start, String end) throws Exception {
        return mvc.perform(post("/api/rooms/" + roomId + "/confirm-availability").with(asInternal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(requestId, start, end)));
    }

    private ResultActions release(Long roomId, String requestId) throws Exception {
        return mvc.perform(post("/api/rooms/" + roomId + "/release").with(asInternal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + requestId + "\"}"));
    }

    private static String body(String requestId, String start, String end) {
        return "{\"requestId\":\"" + requestId + "\",\"bookingId\":1,\"startDate\":\"" + start
                + "\",\"endDate\":\"" + end + "\"}";
    }
}