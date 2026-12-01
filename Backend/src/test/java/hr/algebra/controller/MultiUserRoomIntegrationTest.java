package hr.algebra.controller;

import hr.algebra.model.Room;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

// Several users connected at the same time over a real WebSocket connection
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class MultiUserRoomIntegrationTest {

    @Value("${local.server.port}") private int port;

    @Autowired private MessageRepository messageRepository;
    @Autowired private RoomParticipantRepository participantRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;

    private WebSocketStompClient stompClient;
    private final List<StompSession> sessions = new ArrayList<>();
    private Long roomId;

    // One connected user: what arrives on the room topic and on the user's own topic
    private record Client(StompSession session, BlockingQueue<Map<String, Object>> room,
                          BlockingQueue<Map<String, Object>> own) {}

    @BeforeEach
    void setUp() {
        cleanUp();
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());

        Room room = new Room();
        room.setHost(saveUser("host@example.com", "host"));
        room.setStartTime(Instant.now().minus(1, ChronoUnit.MINUTES));
        room.setDurationMinutes(30);
        room.start();
        roomId = roomRepository.save(room).getId();
    }

    @AfterEach
    void cleanUp() {
        sessions.forEach(s -> { if (s.isConnected()) s.disconnect(); });
        sessions.clear();
        messageRepository.deleteAll();
        participantRepository.deleteAll();
        roomRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ---------- helpers ----------

    private User saveUser(String email, String username) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash("hash");
        return userRepository.save(user);
    }

    private Client connect(User user) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("userId", String.valueOf(user.getId()));
        StompSession session = stompClient.connectAsync("ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
        sessions.add(session);

        Client client = new Client(session, new LinkedBlockingQueue<>(), new LinkedBlockingQueue<>());
        subscribe(session, "/topic/rooms/" + roomId, client.room());
        subscribe(session, "/topic/users/" + user.getId() + "/rooms/" + roomId, client.own());
        // The simple broker sends no receipts, so give the subscriptions a moment to register
        Thread.sleep(300);
        return client;
    }

    private void subscribe(StompSession session, String destination, BlockingQueue<Map<String, Object>> queue) {
        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) { return Map.class; }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) { queue.add((Map<String, Object>) payload); }
        });
    }

    private Client connectAndJoin(String email, String username) throws Exception {
        Client client = connect(saveUser(email, username));
        client.session().send("/app/rooms/" + roomId + "/join", Map.of());
        awaitMessage(client.own(), ofType("ROOM_STATE"));
        return client;
    }

    private void sendChat(Client client, String content) {
        client.session().send("/app/rooms/" + roomId + "/messages", Map.of("content", content));
    }

    // Returns the first message that matches, skipping others (e.g. presence updates)
    private static Map<String, Object> awaitMessage(BlockingQueue<Map<String, Object>> queue,
                                                    Predicate<Map<String, Object>> matches) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            Map<String, Object> message = queue.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
            if (message != null && matches.test(message)) return message;
        }
        throw new AssertionError("Expected message did not arrive");
    }

    private static Predicate<Map<String, Object>> ofType(String type) {
        return message -> type.equals(message.get("type"));
    }

    private static Predicate<Map<String, Object>> presenceWith(int count) {
        return ofType("PRESENCE").and(message -> usernames(message, "participants").size() == count);
    }

    private static Predicate<Map<String, Object>> chat(String content) {
        return ofType("CHAT").and(message -> content.equals(message.get("content")));
    }

    @SuppressWarnings("unchecked")
    private static List<String> usernames(Map<String, Object> message, String listField) {
        return ((List<Map<String, Object>>) message.get(listField)).stream()
                .map(item -> (String) item.get("username"))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private static List<String> contents(Map<String, Object> history) {
        return ((List<Map<String, Object>>) history.get("messages")).stream()
                .map(item -> (String) item.get("content"))
                .toList();
    }

    // ---------- tests ----------

    @Test
    void threeUsersJoin_everyoneSeesAllThree() throws Exception {
        Client emma = connectAndJoin("emma@example.com", "emma_w");
        Client luka = connectAndJoin("luka@example.com", "luka_m");
        Client ana = connectAndJoin("ana@example.com", "ana_k");

        for (Client client : List.of(emma, luka, ana)) {
            Map<String, Object> presence = awaitMessage(client.room(), presenceWith(3));
            assertThat(usernames(presence, "participants")).containsExactlyInAnyOrder("emma_w", "luka_m", "ana_k");
        }
    }

    @Test
    void messageFromOneUser_reachesEveryoneInTheRoom() throws Exception {
        Client emma = connectAndJoin("emma@example.com", "emma_w");
        Client luka = connectAndJoin("luka@example.com", "luka_m");
        Client ana = connectAndJoin("ana@example.com", "ana_k");

        sendChat(emma, "Bok svima");

        for (Client client : List.of(emma, luka, ana)) {
            Map<String, Object> message = awaitMessage(client.room(), chat("Bok svima"));
            assertThat(message.get("senderUsername")).isEqualTo("emma_w");
        }
    }

    @Test
    void messagesSentAtTheSameTime_allArriveAndAreSaved() throws Exception {
        Client emma = connectAndJoin("emma@example.com", "emma_w");
        Client luka = connectAndJoin("luka@example.com", "luka_m");
        Client ana = connectAndJoin("ana@example.com", "ana_k");

        sendChat(emma, "Prva");
        sendChat(luka, "Druga");
        sendChat(ana, "Treca");

        for (Client client : List.of(emma, luka, ana)) {
            List<String> received = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                received.add((String) awaitMessage(client.room(), ofType("CHAT")).get("content"));
            }
            assertThat(received).containsExactlyInAnyOrder("Prva", "Druga", "Treca");
        }
        assertThat(messageRepository.count()).isEqualTo(3);
    }

    @Test
    void lateUser_getsEarlierMessagesFromHistory() throws Exception {
        Client emma = connectAndJoin("emma@example.com", "emma_w");
        Client luka = connectAndJoin("luka@example.com", "luka_m");
        sendChat(emma, "Prva");
        awaitMessage(luka.room(), chat("Prva"));
        sendChat(luka, "Druga");
        awaitMessage(emma.room(), chat("Druga"));

        Client ana = connectAndJoin("ana@example.com", "ana_k");
        ana.session().send("/app/rooms/" + roomId + "/history", Map.of());

        Map<String, Object> history = awaitMessage(ana.own(), ofType("CHAT_HISTORY"));
        assertThat(contents(history)).containsExactly("Prva", "Druga");
    }

    @Test
    void userLeaves_othersSeeUpdatedPresence() throws Exception {
        Client emma = connectAndJoin("emma@example.com", "emma_w");
        connectAndJoin("luka@example.com", "luka_m");
        Client ana = connectAndJoin("ana@example.com", "ana_k");
        awaitMessage(emma.room(), presenceWith(3));

        ana.session().send("/app/rooms/" + roomId + "/leave", Map.of());

        Map<String, Object> presence = awaitMessage(emma.room(), presenceWith(2));
        assertThat(usernames(presence, "participants")).containsExactlyInAnyOrder("emma_w", "luka_m");
    }
}
