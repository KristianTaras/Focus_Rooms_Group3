package hr.algebra.controller;

import hr.algebra.model.Room;
import hr.algebra.model.RoomParticipant;
import hr.algebra.model.User;
import hr.algebra.model.UserRole;
import hr.algebra.repository.RoomParticipantRepository;
import hr.algebra.repository.RoomRepository;
import hr.algebra.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "rooms.scheduler.enabled=false")
class AdminRoomsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomParticipantRepository participantRepository;

    private final List<Long> users = new ArrayList<>();
    private final List<Long> rooms = new ArrayList<>();

    private User admin;
    private User member;

    @BeforeEach
    void setUp() {
        admin = user("adm_boss", UserRole.ADMIN);
        member = user("adm_member", UserRole.USER);

        room("2026-12-01T09:00:00Z", true, false, member);
        room("2026-12-02T09:00:00Z", true, true, member);
        room("2026-12-03T09:00:00Z", false, false);
    }

    @AfterEach
    void tearDown() {
        for (Long roomId : rooms) {
            participantRepository.deleteAll(participantRepository.findByRoomId(roomId));
        }
        roomRepository.deleteAllById(rooms);
        userRepository.deleteAllById(users);
        rooms.clear();
        users.clear();
    }

    private User user(String username, UserRole role) {
        User u = new User();
        u.setEmail(username + "@example.com");
        u.setUsername(username);
        u.setPasswordHash("hash");
        u.setRole(role);
        u = userRepository.save(u);
        users.add(u.getId());
        return u;
    }

    private void room(String start, boolean started, boolean closed, User... participants) {
        Room room = new Room();
        room.setHost(admin);
        room.setStartTime(Instant.parse(start));
        room.setDurationMinutes(60);
        if (started || closed) {
            room.start();
        }
        if (closed) {
            room.close();
        }
        Room saved = roomRepository.save(room);
        rooms.add(saved.getId());
        for (User participant : participants) {
            participantRepository.save(new RoomParticipant(saved, participant));
        }
    }

    private ResultActions adminRooms(User user, String status) throws Exception {
        var request = get("/api/users/" + user.getId() + "/admin/rooms");
        if (status != null) {
            request = request.param("status", status);
        }
        return mockMvc.perform(request);
    }

    @Test
    void adminSeesAllRooms() throws Exception {
        adminRooms(admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void filtersActiveRooms() throws Exception {
        adminRooms(admin, "ACTIVE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].participantCount").value(1));
    }

    @Test
    void filtersClosedRooms() throws Exception {
        adminRooms(admin, "CLOSED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("CLOSED"));
    }

    @Test
    void ordinaryUserIsRejected() throws Exception {
        adminRooms(member, null).andExpect(status().isForbidden());
    }

    @Test
    void unknownStatusIsRejected() throws Exception {
        adminRooms(admin, "NEPOZNATO").andExpect(status().isBadRequest());
    }
}
