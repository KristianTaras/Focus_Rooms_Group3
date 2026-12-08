package hr.algebra.service;

import hr.algebra.exception.RoomJoinException;
import hr.algebra.model.Friendship;
import hr.algebra.model.Room;
import hr.algebra.model.User;
import hr.algebra.repository.FriendshipRepository;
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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// QA tests (G3FR-370): who may join a private room
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class PrivateRoomAccessTest {

    @Autowired private RoomJoinService joins;
    @Autowired private FriendshipRepository friendshipRepository;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;

    private User host;
    private User friend;
    private User stranger;

    @BeforeEach
    void setUp() {
        cleanUp();
        host = saveUser("host.private@example.com", "host");
        friend = saveUser("emma.private@example.com", "emma_w");
        stranger = saveUser("james.private@example.com", "james_c");
    }

    @AfterEach
    void cleanUp() {
        participantRepository.deleteAll();
        roomRepository.deleteAll();
        friendshipRepository.deleteAll();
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

    private Long saveActiveRoom(boolean isPrivate) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(Instant.parse("2026-12-08T10:00:00Z"));
        room.setDurationMinutes(30);
        room.setPrivate(isPrivate);
        room.start();
        return roomRepository.save(room).getId();
    }

    private void makeFriends(User a, User b) {
        Friendship friendship = new Friendship(a, b, Instant.now());
        friendship.accept(Instant.now());
        friendshipRepository.save(friendship);
    }

    private void sendPendingRequest(User from, User to) {
        friendshipRepository.save(new Friendship(from, to, Instant.now()));
    }

    @Test
    void host_canJoinOwnPrivateRoom() {
        Long roomId = saveActiveRoom(true);

        assertThatCode(() -> joins.join(roomId, host.getId())).doesNotThrowAnyException();
        assertThat(participantRepository.existsByRoomIdAndUserId(roomId, host.getId())).isTrue();
    }

    @Test
    void friendOfHost_canJoinPrivateRoom() {
        makeFriends(host, friend);
        Long roomId = saveActiveRoom(true);

        joins.join(roomId, friend.getId());

        assertThat(participantRepository.existsByRoomIdAndUserId(roomId, friend.getId())).isTrue();
    }

    @Test
    void friendship_worksInBothDirections() {
        makeFriends(friend, host);
        Long roomId = saveActiveRoom(true);

        assertThatCode(() -> joins.join(roomId, friend.getId())).doesNotThrowAnyException();
    }

    @Test
    void stranger_cannotJoinPrivateRoom() {
        Long roomId = saveActiveRoom(true);

        assertThatThrownBy(() -> joins.join(roomId, stranger.getId()))
                .isInstanceOf(RoomJoinException.class).hasMessage("Room is private");
        assertThat(participantRepository.existsByRoomIdAndUserId(roomId, stranger.getId())).isFalse();
    }

    @Test
    void pendingFriendRequest_isNotEnoughForPrivateRoom() {
        sendPendingRequest(stranger, host);
        Long roomId = saveActiveRoom(true);

        assertThatThrownBy(() -> joins.join(roomId, stranger.getId()))
                .isInstanceOf(RoomJoinException.class).hasMessage("Room is private");
    }

    @Test
    void publicRoom_isOpenToEveryone() {
        Long roomId = saveActiveRoom(false);

        joins.join(roomId, stranger.getId());

        assertThat(participantRepository.existsByRoomIdAndUserId(roomId, stranger.getId())).isTrue();
    }
}
