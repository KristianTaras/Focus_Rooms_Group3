package hr.algebra.event;

import hr.algebra.dto.RoomEventMessage;
import hr.algebra.model.Room;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import hr.algebra.service.RoomLifecycleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomClosedEventIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired private RoomLifecycleService lifecycle;
    @Autowired private RoomRepository roomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;

    @MockitoBean private SimpMessagingTemplate messaging;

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

    @Test
    void closingRoom_notifiesParticipantsOnRoomTopic() {
        Long id = saveRoom(NOW.minus(1, ChronoUnit.HOURS), 30);

        lifecycle.processDueRooms(NOW);

        verify(messaging).convertAndSend("/topic/rooms/" + id, RoomEventMessage.closed(id, NOW));
    }

    @Test
    void roomThatIsOnlyStarted_sendsNoClosedMessage() {
        saveRoom(NOW, 30);

        lifecycle.processDueRooms(NOW);

        verify(messaging, never()).convertAndSend(anyString(), any(Object.class));
    }
}
