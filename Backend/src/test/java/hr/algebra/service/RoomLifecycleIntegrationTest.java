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

// Scheduler is turned off so only the explicit calls below change the rooms
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomLifecycleIntegrationTest {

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

    private RoomStatus statusOf(Long id) {
        return roomRepository.findById(id).orElseThrow().getStatus();
    }

    @Test
    void roomGoesThroughScheduledActiveClosed() {
        Long id = saveRoom(NOW, 45);

        lifecycle.processDueRooms(NOW.minus(1, ChronoUnit.MINUTES));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.SCHEDULED);

        lifecycle.processDueRooms(NOW);
        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);

        lifecycle.processDueRooms(NOW.plus(44, ChronoUnit.MINUTES));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.ACTIVE);

        lifecycle.processDueRooms(NOW.plus(45, ChronoUnit.MINUTES));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);
    }

    @Test
    void onlyDueRoomsAreChanged() {
        Long due = saveRoom(NOW.minus(5, ChronoUnit.MINUTES), 30);
        Long later = saveRoom(NOW.plus(1, ChronoUnit.HOURS), 30);

        RoomLifecycleService.Result result = lifecycle.processDueRooms(NOW);

        assertThat(result).isEqualTo(new RoomLifecycleService.Result(1, 0));
        assertThat(statusOf(due)).isEqualTo(RoomStatus.ACTIVE);
        assertThat(statusOf(later)).isEqualTo(RoomStatus.SCHEDULED);
    }

    @Test
    void closedRoom_isNotTouchedAgain() {
        Long id = saveRoom(NOW.minus(2, ChronoUnit.HOURS), 30);
        lifecycle.processDueRooms(NOW);
        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);

        RoomLifecycleService.Result again = lifecycle.processDueRooms(NOW.plus(1, ChronoUnit.HOURS));

        assertThat(again).isEqualTo(new RoomLifecycleService.Result(0, 0));
        assertThat(statusOf(id)).isEqualTo(RoomStatus.CLOSED);
    }
}
