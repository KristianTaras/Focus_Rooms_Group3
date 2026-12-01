package hr.algebra.controller;

import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.User;
import hr.algebra.repository.MessageRepository;
import hr.algebra.repository.ProfileRepository;
import hr.algebra.repository.RatingRepository;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class RatingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingRepository ratingRepository;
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
        ratingRepository.deleteAll();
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

    private Room saveRoom(boolean closed) {
        Room room = new Room();
        room.setHost(host);
        room.setStartTime(Instant.parse("2026-12-01T10:00:00Z"));
        room.setDurationMinutes(30);
        room.start();
        if (closed) room.close();
        return roomRepository.save(room);
    }

    private Room closedRoomWithGuest() {
        Room room = saveRoom(true);
        participantRepository.save(new RoomParticipant(room, guest));
        return room;
    }

    private ResultActions rate(Long roomId, Long userId, int score, String comment) throws Exception {
        String commentJson = comment == null ? "null" : "\"" + comment + "\"";
        String body = """
                {"userId":%d,"score":%d,"comment":%s}
                """.formatted(userId, score, commentJson);
        return mockMvc.perform(post("/api/rooms/" + roomId + "/ratings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // ---------- saving ----------

    @Test
    void rate_validRequest_returns201AndSavesRating() throws Exception {
        Room room = closedRoomWithGuest();

        rate(room.getId(), guest.getId(), 5, "Odlicna soba")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(5))
                .andExpect(jsonPath("$.comment").value("Odlicna soba"));

        assertThat(ratingRepository.count()).isEqualTo(1);
    }

    @Test
    void rate_withoutComment_isAllowed() throws Exception {
        Room room = closedRoomWithGuest();

        rate(room.getId(), guest.getId(), 3, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comment").doesNotExist());
    }

    // ---------- validation ----------

    @Test
    void rate_scoreBelowOne_returns400() throws Exception {
        Room room = closedRoomWithGuest();

        rate(room.getId(), guest.getId(), 0, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.score").exists());
    }

    @Test
    void rate_scoreAboveFive_returns400() throws Exception {
        Room room = closedRoomWithGuest();

        rate(room.getId(), guest.getId(), 6, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.score").exists());
    }

    @Test
    void rate_commentTooLong_returns400() throws Exception {
        Room room = closedRoomWithGuest();

        rate(room.getId(), guest.getId(), 4, "a".repeat(501))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.comment").exists());
    }

    @Test
    void rate_roomStillActive_returns400() throws Exception {
        Room room = saveRoom(false);
        participantRepository.save(new RoomParticipant(room, guest));

        rate(room.getId(), guest.getId(), 4, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Room can be rated only after it is closed"));
    }

    @Test
    void rate_userWasNotInRoom_returns400() throws Exception {
        Room room = saveRoom(true);

        rate(room.getId(), guest.getId(), 4, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Only participants can rate the room"));
    }

    @Test
    void rate_unknownRoom_returns404() throws Exception {
        rate(999_999L, guest.getId(), 4, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Room not found"));
    }

    // ---------- double submit ----------

    @Test
    void rate_secondTime_returns409AndKeepsFirstRating() throws Exception {
        Room room = closedRoomWithGuest();
        rate(room.getId(), guest.getId(), 5, "Prva").andExpect(status().isCreated());

        rate(room.getId(), guest.getId(), 1, "Druga")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("You have already rated this room"));

        assertThat(ratingRepository.count()).isEqualTo(1);
        assertThat(ratingRepository.findAll().get(0).getScore()).isEqualTo(5);
    }

    @Test
    void rate_twoRequestsAtTheSameTime_onlyOneIsSaved() throws Exception {
        Room room = closedRoomWithGuest();
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> request = () -> {
            start.await();
            return rate(room.getId(), guest.getId(), 4, null).andReturn().getResponse().getStatus();
        };

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = List.of(pool.submit(request), pool.submit(request));
            start.countDown();

            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(ratingRepository.count()).isEqualTo(1);
    }
}
