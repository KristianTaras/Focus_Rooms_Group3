package hr.algebra.service;

import hr.algebra.dto.ChatHistoryMessage;
import hr.algebra.dto.ChatMessage;
import hr.algebra.exception.ChatException;
import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.User;
import hr.algebra.repository.MessageRepository;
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
class ChatServiceIntegrationTest {

    @Autowired private ChatService chat;
    @Autowired private MessageRepository messageRepository;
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
        messageRepository.deleteAll();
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

    private Room saveRoom(boolean active) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(Instant.parse("2026-12-01T10:00:00Z"));
        room.setDurationMinutes(30);
        if (active) room.start();
        return roomRepository.save(room);
    }

    private void joinRoom(Room room, User user) {
        participantRepository.save(new RoomParticipant(room, user));
    }

    @Test
    void send_participantInActiveRoom_savesAndReturnsMessage() {
        Room room = saveRoom(true);
        joinRoom(room, guest);

        ChatMessage message = chat.send(room.getId(), guest.getId(), "  Bok svima!  ");

        assertThat(message.type()).isEqualTo(ChatMessage.CHAT);
        assertThat(message.content()).isEqualTo("Bok svima!");
        assertThat(message.senderUsername()).isEqualTo("emma_w");
        assertThat(messageRepository.count()).isEqualTo(1);
    }

    @Test
    void send_userNotInRoom_isRejected() {
        Room room = saveRoom(true);

        assertThatThrownBy(() -> chat.send(room.getId(), guest.getId(), "Bok"))
                .isInstanceOf(ChatException.class)
                .hasMessage("You are not in this room");
        assertThat(messageRepository.count()).isZero();
    }

    @Test
    void send_roomNotActive_isRejected() {
        Room room = saveRoom(false);
        joinRoom(room, guest);

        assertThatThrownBy(() -> chat.send(room.getId(), guest.getId(), "Bok"))
                .isInstanceOf(ChatException.class)
                .hasMessage("Room is not active");
    }

    @Test
    void send_emptyMessage_isRejected() {
        Room room = saveRoom(true);
        joinRoom(room, guest);

        assertThatThrownBy(() -> chat.send(room.getId(), guest.getId(), "   "))
                .isInstanceOf(ChatException.class)
                .hasMessage("Message is empty");
    }

    @Test
    void send_tooLongMessage_isRejected() {
        Room room = saveRoom(true);
        joinRoom(room, guest);

        assertThatThrownBy(() -> chat.send(room.getId(), guest.getId(), "a".repeat(ChatService.MAX_LENGTH + 1)))
                .isInstanceOf(ChatException.class)
                .hasMessage("Message is too long");
    }

    @Test
    void history_returnsEarlierMessagesOldestFirst() {
        Room room = saveRoom(true);
        joinRoom(room, host);
        joinRoom(room, guest);
        chat.send(room.getId(), host.getId(), "Prva");
        chat.send(room.getId(), guest.getId(), "Druga");

        ChatHistoryMessage history = chat.history(room.getId(), guest.getId());

        assertThat(history.type()).isEqualTo(ChatHistoryMessage.CHAT_HISTORY);
        assertThat(history.messages()).extracting(ChatMessage::content).containsExactly("Prva", "Druga");
    }

    @Test
    void history_userNotInRoom_isRejected() {
        Room room = saveRoom(true);

        assertThatThrownBy(() -> chat.history(room.getId(), guest.getId()))
                .isInstanceOf(ChatException.class);
    }
}
