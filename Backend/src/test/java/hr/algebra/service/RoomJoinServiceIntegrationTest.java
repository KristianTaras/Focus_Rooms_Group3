package hr.algebra.service;

import hr.algebra.dto.ParticipantResponse;
import hr.algebra.exception.RoomJoinException;
import hr.algebra.exception.UserNotFoundException;
import hr.algebra.model.Room;
import hr.algebra.model.User;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RoomParticipantRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RoomJoinServiceIntegrationTest {

    @Autowired private RoomJoinService joins;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;

    private User host;
    private User guest;

    @BeforeEach
    void setUp() {
        cleanUp();
        host = saveUser("host@example.com", "host");
        guest = saveUser("emma.wilson@example.com", "emma_w");
    }

    @AfterEach
    void cleanUp() {
        participantRepository.deleteAll();
        roomRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.save(user);
    }

    private Long saveRoom(boolean active, boolean closed) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(Instant.parse("2026-12-01T10:00:00Z"));
        room.setDurationMinutes(30);
        if (active || closed) room.start();
        if (closed) room.close();
        return roomRepository.save(room).getId();
    }

    @Test
    void join_activeRoom_savesParticipant() {
        Long roomId = saveRoom(true, false);

        ParticipantResponse response = joins.join(roomId, guest.getId());

        assertThat(response).isEqualTo(new ParticipantResponse(guest.getId(), "emma_w"));
        assertThat(participantRepository.existsByRoomIdAndUserId(roomId, guest.getId())).isTrue();
    }

    @Test
    void joiningTwice_keepsSingleParticipantRow() {
        Long roomId = saveRoom(true, false);

        joins.join(roomId, guest.getId());
        joins.join(roomId, guest.getId());

        assertThat(participantRepository.findByRoomId(roomId)).hasSize(1);
    }

    @Test
    void join_scheduledRoom_isRejected() {
        Long roomId = saveRoom(false, false);

        assertThatThrownBy(() -> joins.join(roomId, guest.getId()))
                .isInstanceOf(RoomJoinException.class).hasMessage("Room is not active");
        assertThat(participantRepository.count()).isZero();
    }

    @Test
    void join_closedRoom_isRejected() {
        Long roomId = saveRoom(false, true);

        assertThatThrownBy(() -> joins.join(roomId, guest.getId()))
                .isInstanceOf(RoomJoinException.class).hasMessage("Room is not active");
    }

    @Test
    void join_unknownRoom_isRejected() {
        assertThatThrownBy(() -> joins.join(999999L, guest.getId()))
                .isInstanceOf(RoomJoinException.class).hasMessage("Room not found");
    }

    @Test
    void join_unknownUser_isRejected() {
        Long roomId = saveRoom(true, false);

        assertThatThrownBy(() -> joins.join(roomId, 999999L)).isInstanceOf(UserNotFoundException.class);
    }
}
