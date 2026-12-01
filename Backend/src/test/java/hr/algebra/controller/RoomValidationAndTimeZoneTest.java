package hr.algebra.controller;

import hr.algebra.model.Room;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.service.RoomLifecycleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// QA tests (G3FR-257): room time validation and storing times in UTC
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomValidationAndTimeZoneTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private UserRepository userRepository;

    private Long hostId;

    @BeforeEach
    void setUp() {
        cleanUp();
        User host = new User();
        host.setEmail("host@example.com");
        host.setUsername("host");
        host.setPasswordHash("hash");
        hostId = userRepository.save(host).getId();
    }

    @AfterEach
    void cleanUp() {
        participantRepository.deleteAll();
        roomRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    private ResultActions create(String startTime, String duration) throws Exception {
        String body = """
                {"hostId":%d,"startTime":%s,"durationMinutes":%s}
                """.formatted(hostId, startTime, duration);
        return mockMvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String quoted(Object value) {
        return "\"" + value + "\"";
    }

    // Future time, whole minutes, so the comparison in assertions is exact
    private Instant tomorrowUtc() {
        return Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
    }

    private Room onlyRoom() {
        assertThat(roomRepository.count()).isEqualTo(1);
        return roomRepository.findAll().get(0);
    }

    // ---------- time zones ----------

    // API contract: the client converts local time to UTC and sends it with "Z"
    // (frontend does this in roomTime.js with toISOString())

    @Test
    void localZagrebTimeConvertedToUtc_isStoredUnchanged() throws Exception {
        LocalDateTime zagrebLocal = LocalDateTime.now(ZoneId.of("Europe/Zagreb"))
                .plusDays(1).truncatedTo(ChronoUnit.MINUTES);
        Instant utc = zagrebLocal.atZone(ZoneId.of("Europe/Zagreb")).toInstant();

        create(quoted(utc), "60").andExpect(status().isCreated());

        assertThat(onlyRoom().getStartTime()).isEqualTo(utc);
    }

    @Test
    void timeWithOffsetInsteadOfUtc_isRejected() throws Exception {
        OffsetDateTime withOffset = tomorrowUtc().atOffset(ZoneOffset.ofHours(1));

        create(quoted(withOffset), "60").andExpect(status().isBadRequest());

        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void response_returnsStartTimeInUtc() throws Exception {
        Instant start = tomorrowUtc();

        create(quoted(start), "60")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startTime").value(start.toString()));
    }

    @Test
    void timeWithoutZone_isRejected() throws Exception {
        LocalDateTime local = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);

        create(quoted(local), "60").andExpect(status().isBadRequest());

        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void pastTimeInUtc_isRejected() throws Exception {
        Instant past = Instant.now().minus(1, ChronoUnit.MINUTES);

        create(quoted(past), "60")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.startTime").exists());
    }

    @Test
    void roomOverDaylightSavingChange_endsAfterRealDuration() {
        // Zagreb moves clocks from 02:00 to 03:00 on 28 March 2027
        Instant start = ZonedDateTime.of(2027, 3, 28, 1, 30, 0, 0, ZoneId.of("Europe/Zagreb")).toInstant();
        Room room = new Room();
        room.setStartTime(start);
        room.setDurationMinutes(60);

        Instant end = RoomLifecycleService.endTime(room);

        assertThat(end).isEqualTo(start.plus(60, ChronoUnit.MINUTES));
        assertThat(end.atZone(ZoneId.of("Europe/Zagreb")).getHour()).isEqualTo(3);
    }

    // ---------- validation ----------

    @ParameterizedTest
    @ValueSource(ints = {15, 30, 120, 240})
    void allowedDurations_areAccepted(int minutes) throws Exception {
        create(quoted(tomorrowUtc()), String.valueOf(minutes)).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(ints = {-15, 0, 5, 14, 255, 300})
    void durationsOutsideRange_areRejected(int minutes) throws Exception {
        create(quoted(tomorrowUtc()), String.valueOf(minutes))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.durationMinutes").exists());

        assertThat(roomRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 25, 59, 61, 235})
    void durationsNotMultipleOf15_areRejected(int minutes) throws Exception {
        create(quoted(tomorrowUtc()), String.valueOf(minutes))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Duration must be a multiple of 15 minutes"));
    }

    @Test
    void missingStartTime_isRejected() throws Exception {
        create("null", "60")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.startTime").exists());
    }

    @Test
    void missingDuration_isRejected() throws Exception {
        create(quoted(tomorrowUtc()), "null")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.durationMinutes").exists());
    }

    @Test
    void invalidDateText_isRejected() throws Exception {
        create(quoted("2026-13-45T25:00:00Z"), "60").andExpect(status().isBadRequest());

        assertThat(roomRepository.count()).isZero();
    }

    @Test
    void newRoom_isAlwaysScheduled() throws Exception {
        create(quoted(tomorrowUtc()), "45")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }
}
