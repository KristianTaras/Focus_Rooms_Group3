package hr.algebra.service;

import hr.algebra.model.Room;
import hr.algebra.model.RoomStatus;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

// Edge cases for the room scheduler, using simulated time (processDueRooms(now))
// against the real database queries
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomLifecycleEdgeCasesTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired private RoomLifecycleService lifecycle;
    @Autowired private RoomRepository roomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;

    private User host;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
        User user = new User();
        user.setEmail("host@example.com");
        user.setUsername("host");
        user.setPasswordHash("hash");
        host = userRepository.save(user);
    }

    @AfterEach
    void tearDown() {
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    private Long saveRoom(Instant start, int minutes) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(start);
        room.setDurationMinutes(minutes);
        return roomRepository.save(room).getId();
    }

    private Long saveActiveRoom(Instant start, int minutes) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(start);
        room.setDurationMinutes(minutes);
        room.start();
        return roomRepository.save(room).getId();
    }

    private RoomStatus statusOf(Long id) {
        return roomRepository.findById(id).orElseThrow().getStatus();
    }

    @Test
    void oneSecondBeforeStart_roomStaysScheduled() {
        Long id = saveRoom(NOW, 30);

        lifecycle.processDueRooms(NOW.minusSeconds(1));

        assertThat(statusOf(id)).isEqualTo(RoomStatus.SCHEDULED);
    }

    @Test
    void exactlyAtStart_roomIsStarted() {
        Long id = saveRoom(NOW, 30);

        lifecycle.processDueRooms(NOW);

        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);
    }

    @Test
    void oneSecondBeforeEnd_roomStaysActive() {
        Long id = saveActiveRoom(NOW, 30);

        lifecycle.processDueRooms(NOW.plus(30, ChronoUnit.MINUTES).minusSeconds(1));

        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);
    }

    @Test
    void exactlyAtEnd_roomIsClosed() {
        Long id = saveActiveRoom(NOW, 30);

        lifecycle.processDueRooms(NOW.plus(30, ChronoUnit.MINUTES));

        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);
    }

    @Test
    void severalRoomsInOneRun_eachGetsTheRightStatus() {
        Long missed = saveRoom(NOW.minus(3, ChronoUnit.HOURS), 60);
        Long startingNow = saveRoom(NOW, 30);
        Long stillRunning = saveActiveRoom(NOW.minus(10, ChronoUnit.MINUTES), 30);
        Long finished = saveActiveRoom(NOW.minus(1, ChronoUnit.HOURS), 30);
        Long future = saveRoom(NOW.plus(1, ChronoUnit.DAYS), 30);

        RoomLifecycleService.Result result = lifecycle.processDueRooms(NOW);

        assertThat(result).isEqualTo(new RoomLifecycleService.Result(2, 2));
        assertThat(statusOf(missed)).isEqualTo(RoomStatus.CLOSED);
        assertThat(statusOf(startingNow)).isEqualTo(RoomStatus.ACTIVE);
        assertThat(statusOf(stillRunning)).isEqualTo(RoomStatus.ACTIVE);
        assertThat(statusOf(finished)).isEqualTo(RoomStatus.CLOSED);
        assertThat(statusOf(future)).isEqualTo(RoomStatus.SCHEDULED);
    }

    @Test
    void roomOverMidnight_closesOnTheNextDay() {
        Instant lateEvening = Instant.parse("2026-12-01T23:30:00Z");
        Long id = saveRoom(lateEvening, 60);

        lifecycle.processDueRooms(lateEvening);
        lifecycle.processDueRooms(Instant.parse("2026-12-02T00:29:00Z"));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);

        lifecycle.processDueRooms(Instant.parse("2026-12-02T00:30:00Z"));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);
    }

    @Test
    void longestRoom_closesAfterFourHours() {
        Long id = saveRoom(NOW, 240);

        lifecycle.processDueRooms(NOW);
        lifecycle.processDueRooms(NOW.plus(3, ChronoUnit.HOURS).plus(59, ChronoUnit.MINUTES));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);

        lifecycle.processDueRooms(NOW.plus(4, ChronoUnit.HOURS));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);
    }

    @Test
    void sameMomentTwice_roomIsClosedOnlyOnce() {
        saveActiveRoom(NOW.minus(1, ChronoUnit.HOURS), 30);

        RoomLifecycleService.Result first = lifecycle.processDueRooms(NOW);
        RoomLifecycleService.Result second = lifecycle.processDueRooms(NOW);

        assertThat(first.closed()).isEqualTo(1);
        assertThat(second.closed()).isZero();
    }
}
